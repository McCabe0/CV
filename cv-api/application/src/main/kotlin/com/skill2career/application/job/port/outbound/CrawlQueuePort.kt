package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.TrackedCompany

/** Queues one company's crawl for whichever job-worker is free. */
interface CrawlQueuePort {
    fun queue(company: TrackedCompany)
}
