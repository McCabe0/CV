package com.skill2career.application.job.port.inbound

/** Queues one tracked company's crawl now, rather than waiting for the next day's. */
interface CrawlNowUseCase {
    fun crawl(id: Long)
}
