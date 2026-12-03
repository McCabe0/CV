package com.skill2career.application.job.port.inbound

import java.time.LocalDate

/**
 * The daily crawl: one queued crawl per company, so the work spreads over the job-workers. Every
 * job-worker asks; only the first to claim [today] queues it. Returns whether this call queued it.
 */
interface ScheduleCrawlUseCase {
    fun schedule(today: LocalDate): Boolean
}
