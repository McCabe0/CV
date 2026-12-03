package com.skill2career.app.schedule

import com.skill2career.adapter.inbound.scheduler.CrawlScheduler
import org.springframework.scheduling.annotation.Scheduled

/**
 * Asks for the day's crawl soon after the start, then every hour. Only the first ask each day, from any
 * job-worker, queues it, so a worker that was down still crawls that day, and none crawls it twice.
 */
class CrawlSchedule(
    private val scheduler: CrawlScheduler,
) {
    @Scheduled(
        initialDelayString = "\${jobs.crawl.first-check-ms:60000}",
        fixedDelayString = "\${jobs.crawl.check-every-ms:3600000}",
    )
    fun check() = scheduler.run()
}
