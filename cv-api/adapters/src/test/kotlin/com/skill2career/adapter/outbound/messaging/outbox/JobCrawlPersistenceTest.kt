package com.skill2career.adapter.outbound.messaging.outbox

import com.skill2career.adapter.common.messaging.Topics
import com.skill2career.adapter.common.messaging.message.CrawlMessage
import com.skill2career.adapter.outbound.messaging.outbox.OutboxWriter
import com.skill2career.adapter.outbound.messaging.outbox.repository.OutboxRepository
import com.skill2career.adapter.outbound.persistence.PostgresTest
import com.skill2career.adapter.outbound.persistence.job.CrawlRunPersistenceAdapter
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import org.assertj.core.api.Assertions.assertThat
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Import
import java.time.LocalDate
import kotlin.test.Test

@Import(OutboxCrawlQueue::class, OutboxWriter::class, CrawlRunPersistenceAdapter::class)
class JobCrawlPersistenceTest : PostgresTest() {
    @Autowired
    lateinit var queue: OutboxCrawlQueue

    @Autowired
    lateinit var runs: CrawlRunPersistenceAdapter

    @Autowired
    lateinit var outbox: OutboxRepository

    @Test
    fun `queues a company's crawl in the outbox, keyed by the company`() {
        queue.queue(COMPANY)

        val queued = outbox.findAll().single()
        assertThat(queued.topic).isEqualTo(Topics.JOBS_CRAWL)
        assertThat(queued.messageKey).isEqualTo(COMPANY.id.toString())
        assertThat(CrawlMessage.read(queued.payload)).isEqualTo(CrawlMessage(queued.eventId, COMPANY.id!!))
    }

    @Test
    fun `claims a day once`() {
        val day = LocalDate.parse("2026-11-23")

        assertThat(runs.claim(day)).isTrue()
        assertThat(runs.claim(day)).isFalse()
        assertThat(runs.claim(day.plusDays(1))).isTrue()
    }
}
