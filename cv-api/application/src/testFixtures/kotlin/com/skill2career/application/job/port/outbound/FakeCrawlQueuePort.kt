package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.TrackedCompany

class FakeCrawlQueuePort : CrawlQueuePort {
    val queued = mutableListOf<Long>()

    override fun queue(company: TrackedCompany) {
        queued += company.id!!
    }
}
