package com.skill2career.adapter.outbound.messaging.outbox

import com.skill2career.application.job.port.outbound.CrawlQueuePort
import com.skill2career.domain.job.model.TrackedCompany
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [CrawlQueuePort] port, on the outbox: the crawl is sent to kafka once the transaction queueing it commits. */
@Repository
@Transactional
class OutboxCrawlQueue(
    private val outbox: OutboxWriter,
) : CrawlQueuePort {
    override fun queue(company: TrackedCompany) {
        outbox.crawl(company.id!!)
    }
}
