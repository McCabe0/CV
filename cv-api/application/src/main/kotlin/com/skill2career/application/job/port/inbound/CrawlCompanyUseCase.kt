package com.skill2career.application.job.port.inbound

/**
 * Crawls one company's board, so our copy of its jobs matches what the board lists now, and records how
 * it went. A board that fails throws before anything is saved, so its jobs stay as they were, and the
 * crawl can be retried. A company untracked since its crawl was queued is skipped, so its jobs stay closed.
 */
interface CrawlCompanyUseCase {
    fun crawl(companyId: Long)
}
