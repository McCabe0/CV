package com.skill2career.adapter.outbound.messaging.outbox

import com.skill2career.adapter.common.messaging.Topics
import com.skill2career.adapter.common.messaging.message.CrawlMessage
import com.skill2career.adapter.common.messaging.message.FitMessage
import com.skill2career.adapter.common.messaging.message.RequestMessage
import com.skill2career.adapter.outbound.messaging.outbox.entity.OutboxEntity
import com.skill2career.adapter.outbound.messaging.outbox.repository.OutboxRepository
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Writes the messages a change announces to the outbox, in the caller's transaction, so each is sent only
 * once that change commits, and never without it. [OutboxRelay] sends them on. See decisions/messaging.md.
 */
@Component
class OutboxWriter(
    private val outbox: OutboxRepository,
) {
    /** A CV request for the cv-worker to take as far as it can. */
    fun cvWork(requestId: Long) {
        val message = RequestMessage(UUID.randomUUID(), requestId)
        save(message.eventId, Topics.CV_REQUESTED, requestId, message.write())
    }

    /** A CV request changed, for the api instances' progress streams. */
    fun cvProgress(requestId: Long) {
        val message = RequestMessage(UUID.randomUUID(), requestId)
        save(message.eventId, Topics.CV_PROGRESS, requestId, message.write())
    }

    /** One company's board for a job-worker to crawl. */
    fun crawl(companyId: Long) {
        val message = CrawlMessage(UUID.randomUUID(), companyId)
        save(message.eventId, Topics.JOBS_CRAWL, companyId, message.write())
    }

    /** A fit summary for the cv-worker to write. */
    fun fit(summaryId: Long) {
        val message = FitMessage(UUID.randomUUID(), summaryId)
        save(message.eventId, Topics.JOBS_FIT, summaryId, message.write())
    }

    private fun save(
        eventId: UUID,
        topic: String,
        key: Long,
        payload: String,
    ) {
        outbox.save(OutboxEntity(eventId = eventId, topic = topic, messageKey = key.toString(), payload = payload))
    }
}
