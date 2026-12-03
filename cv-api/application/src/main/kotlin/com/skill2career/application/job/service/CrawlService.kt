package com.skill2career.application.job.service

import com.skill2career.application.job.exception.NoJobBoard
import com.skill2career.application.job.exception.TrackedCompanyNotFound
import com.skill2career.application.job.port.inbound.CrawlCompanyUseCase
import com.skill2career.application.job.port.inbound.RecordCrawlFailureUseCase
import com.skill2career.application.job.port.inbound.ScheduleCrawlUseCase
import com.skill2career.application.job.port.outbound.CrawlQueuePort
import com.skill2career.application.job.port.outbound.CrawlResultPort
import com.skill2career.application.job.port.outbound.CrawlRunPort
import com.skill2career.application.job.port.outbound.JobBoardPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.domain.job.model.CrawlResult
import com.skill2career.domain.job.service.JobReconciler
import java.time.Clock
import java.time.LocalDate

/** What the job-worker does: the daily crawl, each company's crawl, and recording a crawl that failed. */
class CrawlService(
    private val companies: TrackedCompanyPort,
    boards: List<JobBoardPort>,
    private val jobs: JobPort,
    private val results: CrawlResultPort,
    private val runs: CrawlRunPort,
    private val queue: CrawlQueuePort,
    private val clock: Clock,
) : ScheduleCrawlUseCase,
    CrawlCompanyUseCase,
    RecordCrawlFailureUseCase {
    private val boards = boards.associateBy { it.type }

    override fun schedule(today: LocalDate): Boolean {
        if (!runs.claim(today)) return false
        companies.all().filter { it.tracked }.forEach(queue::queue)
        return true
    }

    override fun crawl(companyId: Long) {
        val company = companies.find(companyId) ?: throw TrackedCompanyNotFound(companyId)
        if (!company.tracked) return
        val board = boards[company.source] ?: throw NoJobBoard(company.source)
        val listed = board.fetch(company)
        val now = clock.instant()
        val changed = JobReconciler.reconcile(company, jobs.forCompany(companyId), listed, now)
        if (changed.isNotEmpty()) jobs.saveAll(changed)
        results.record(CrawlResult.worked(companyId, now, listed.size, changed))
    }

    override fun record(
        companyId: Long,
        error: String?,
        lastTry: Boolean,
    ) {
        val reason = error?.takeIf { it.isNotBlank() } ?: "no reason given"
        val at = clock.instant()
        results.record(if (lastTry) CrawlResult.parked(companyId, at, reason) else CrawlResult.failed(companyId, at, reason))
    }
}
