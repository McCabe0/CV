package com.skill2career.adapter.inbound.scheduler

import com.skill2career.application.job.port.inbound.ScheduleCrawlUseCase
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Asks for today's crawl, as every job-worker does each hour: the first to ask each day queues it. The
 * claim and the queued crawls are one transaction. Days are UTC, so every worker agrees on what today is.
 */
@Component
@Transactional
class CrawlScheduler(
    private val schedule: ScheduleCrawlUseCase,
    private val clock: Clock,
) {
    fun run() {
        val today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC)
        if (schedule.schedule(today)) log.info("Queued the crawl of every tracked company's board for {}", today)
    }

    private companion object {
        val log = LoggerFactory.getLogger(CrawlScheduler::class.java)
    }
}
