package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.CrawlResult

class FakeCrawlResultPort : CrawlResultPort {
    private val recorded = mutableListOf<CrawlResult>()

    override fun record(result: CrawlResult) {
        recorded += result
    }

    override fun latest(): Map<Long, CrawlResult> = recorded.associateBy { it.companyId }
}
