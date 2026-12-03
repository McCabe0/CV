package com.skill2career.app.wiring

import com.skill2career.adapter.inbound.messaging.JobCrawlListener
import com.skill2career.adapter.inbound.scheduler.CrawlScheduler
import com.skill2career.adapter.outbound.persistence.job.CrawlRunPersistenceAdapter
import com.skill2career.app.role.AppRole
import com.skill2career.app.role.ConditionalOnRole
import com.skill2career.app.schedule.CrawlSchedule
import com.skill2career.application.job.port.outbound.CrawlQueuePort
import com.skill2career.application.job.port.outbound.CrawlResultPort
import com.skill2career.application.job.port.outbound.CrawlRunPort
import com.skill2career.application.job.port.outbound.JobBoardPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.job.service.CrawlService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import java.time.Clock

/**
 * The job-worker: asks for the day's crawl each hour, and crawls each queued company's board, from
 * [JobBoardWiring]. See decisions/jobs.md.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnRole(AppRole.JOB_WORKER)
@Import(JobBoardWiring::class, JobCrawlListener::class, CrawlScheduler::class, CrawlRunPersistenceAdapter::class)
class JobWorkerWiring {
    @Bean
    fun crawlService(
        companies: TrackedCompanyPort,
        boards: List<JobBoardPort>,
        jobs: JobPort,
        results: CrawlResultPort,
        runs: CrawlRunPort,
        queue: CrawlQueuePort,
        clock: Clock,
    ): CrawlService = CrawlService(companies, boards, jobs, results, runs, queue, clock)

    @Bean
    fun crawlSchedule(scheduler: CrawlScheduler): CrawlSchedule = CrawlSchedule(scheduler)
}
