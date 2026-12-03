package com.skill2career.adapter.inbound.messaging

import com.skill2career.adapter.common.messaging.Topics
import com.skill2career.adapter.common.messaging.message.CrawlMessage
import com.skill2career.adapter.inbound.messaging.processed.ProcessedEventEntity
import com.skill2career.adapter.inbound.messaging.processed.ProcessedEventRepository
import com.skill2career.adapter.outbound.jobboard.exception.UnknownJobBoard
import com.skill2career.application.job.exception.NoJobBoard
import com.skill2career.application.job.exception.TrackedCompanyNotFound
import com.skill2career.application.job.port.inbound.CrawlCompanyUseCase
import com.skill2career.application.job.port.inbound.RecordCrawlFailureUseCase
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.BackOff
import org.springframework.kafka.annotation.DltHandler
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.annotation.RetryableTopic
import org.springframework.kafka.retrytopic.SameIntervalTopicReuseStrategy
import org.springframework.kafka.support.KafkaHeaders
import org.springframework.stereotype.Component

/**
 * The job-worker: crawls each queued company's board. A failure, eg the board being down, is logged,
 * recorded for the admin zone, and retries the message on `jobs.crawl.retry`, after a delay. After the
 * last try it is parked on `jobs.crawl.dlq`, recorded as parked, and the company's jobs stay as they were
 * until the next day's crawl. A board or company that does not exist goes straight there: retrying will
 * not make it. See decisions/messaging.md.
 */
@Component
class JobCrawlListener(
    private val crawl: CrawlCompanyUseCase,
    private val processed: ProcessedEventRepository,
    private val recordFailure: RecordCrawlFailureUseCase,
) {
    @RetryableTopic(
        attempts = "\${jobs.crawl.attempts:3}",
        backOff = BackOff(delayString = "\${jobs.crawl.retry-delay-ms:60000}"),
        retryTopicSuffix = ".retry",
        dltTopicSuffix = ".dlq",
        sameIntervalTopicReuseStrategy = SameIntervalTopicReuseStrategy.SINGLE_TOPIC,
        exclude = [UnknownJobBoard::class, TrackedCompanyNotFound::class, NoJobBoard::class],
    )
    @KafkaListener(topics = [Topics.JOBS_CRAWL], groupId = "job-worker")
    fun onCrawl(payload: String) {
        val message = CrawlMessage.read(payload)
        if (processed.existsById(message.eventId)) return
        try {
            crawl.crawl(message.companyId)
        } catch (failure: Exception) {
            log.warn("Company {}'s board could not be crawled, it will be retried: {}", message.companyId, failure.message)
            tryToRecord(message.companyId, failure.message, lastTry = false)
            throw failure
        }
        processed.save(ProcessedEventEntity(message.eventId))
    }

    /**
     * Every try failed. The last try's error is on the parked record, in spring's exception header, as
     * bytes, after "Listener failed; ".
     */
    @DltHandler
    fun parked(record: ConsumerRecord<String, String>) {
        val message = CrawlMessage.read(record.value())
        val error =
            record
                .headers()
                .lastHeader(KafkaHeaders.EXCEPTION_MESSAGE)
                ?.value()
                ?.toString(Charsets.UTF_8)
                ?.removePrefix(LISTENER_FAILED)
        log.error(
            "Company {}'s crawl parked on {}.dlq after its last try; its jobs stay as they were until tomorrow's crawl: {}",
            message.companyId,
            Topics.JOBS_CRAWL,
            error,
        )
        tryToRecord(message.companyId, error, lastTry = true)
    }

    /** Records the failure, if it can: failing to record it must not change how the crawl is retried. */
    private fun tryToRecord(
        companyId: Long,
        error: String?,
        lastTry: Boolean,
    ) {
        try {
            recordFailure.record(companyId, error, lastTry)
        } catch (unrecorded: Exception) {
            log.warn("Company {}'s failed crawl could not be recorded: {}", companyId, unrecorded.message)
        }
    }

    private companion object {
        val log = LoggerFactory.getLogger(JobCrawlListener::class.java)

        /** What spring puts before the crawl's own error, on the parked record. */
        const val LISTENER_FAILED = "Listener failed; "
    }
}
