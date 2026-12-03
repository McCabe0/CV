package com.skill2career.application.job.port.inbound

/**
 * Records a crawl that failed, and why: failed while it will be tried again, parked after its [lastTry].
 * The crawl's own work is undone when it fails, so this is recorded on its own.
 */
interface RecordCrawlFailureUseCase {
    fun record(
        companyId: Long,
        error: String?,
        lastTry: Boolean,
    )
}
