package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.CrawlResult

/** How each company's crawls went, for the admin zone. */
interface CrawlResultPort {
    fun record(result: CrawlResult)

    /** Each company's latest crawl, by company id. */
    fun latest(): Map<Long, CrawlResult>
}
