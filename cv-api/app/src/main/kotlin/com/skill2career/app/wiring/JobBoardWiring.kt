package com.skill2career.app.wiring

import com.skill2career.adapter.outbound.jobboard.AshbyBoard
import com.skill2career.adapter.outbound.jobboard.GreenhouseBoard
import com.skill2career.adapter.outbound.jobboard.LeverBoard
import com.skill2career.adapter.outbound.jobboard.WorkableBoard
import com.skill2career.adapter.outbound.jobboard.config.JobBoardSettings
import com.skill2career.adapter.outbound.messaging.outbox.OutboxCrawlQueue
import com.skill2career.application.job.port.outbound.JobBoardPort
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import java.time.Clock

/**
 * The job boards, and the queue of crawls: the job-worker crawls the boards, and the api reads one when
 * an admin adds a company, then queues its crawl. The boards' urls can be changed, so the tests and the
 * local e2e stack can play them. See decisions/jobs.md.
 */
@Configuration(proxyBeanMethods = false)
@Import(OutboxCrawlQueue::class)
class JobBoardWiring {
    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun greenhouse(
        @Value("\${jobs.boards.greenhouse-url:${GreenhouseBoard.BOARDS}}") url: String,
    ): JobBoardPort = GreenhouseBoard(JobBoardSettings(url))

    @Bean
    fun lever(
        @Value("\${jobs.boards.lever-url:${LeverBoard.BOARDS}}") url: String,
    ): JobBoardPort = LeverBoard(JobBoardSettings(url))

    @Bean
    fun ashby(
        @Value("\${jobs.boards.ashby-url:${AshbyBoard.BOARDS}}") url: String,
    ): JobBoardPort = AshbyBoard(JobBoardSettings(url))

    @Bean
    fun workable(
        @Value("\${jobs.boards.workable-url:${WorkableBoard.BOARDS}}") url: String,
    ): JobBoardPort = WorkableBoard(JobBoardSettings(url))
}
