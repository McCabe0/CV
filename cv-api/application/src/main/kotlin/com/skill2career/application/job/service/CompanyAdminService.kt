package com.skill2career.application.job.service

import com.skill2career.application.job.exception.CompanyAlreadyTracked
import com.skill2career.application.job.exception.CompanyNotTracked
import com.skill2career.application.job.exception.NoJobBoard
import com.skill2career.application.job.exception.TrackedCompanyNotFound
import com.skill2career.application.job.model.CompanyHealth
import com.skill2career.application.job.port.inbound.CrawlNowUseCase
import com.skill2career.application.job.port.inbound.ListCompaniesUseCase
import com.skill2career.application.job.port.inbound.StopTrackingUseCase
import com.skill2career.application.job.port.inbound.TrackCompanyUseCase
import com.skill2career.application.job.port.outbound.CrawlQueuePort
import com.skill2career.application.job.port.outbound.CrawlResultPort
import com.skill2career.application.job.port.outbound.JobBoardPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany
import com.skill2career.domain.job.service.JobReconciler
import java.time.Clock

/** What an admin does with the tracked companies, in the admin zone. See decisions/jobs.md. */
class CompanyAdminService(
    private val companies: TrackedCompanyPort,
    private val jobs: JobPort,
    private val results: CrawlResultPort,
    boards: List<JobBoardPort>,
    private val queue: CrawlQueuePort,
    private val clock: Clock,
) : ListCompaniesUseCase,
    TrackCompanyUseCase,
    StopTrackingUseCase,
    CrawlNowUseCase {
    private val boards = boards.associateBy { it.type }

    override fun list(): List<CompanyHealth> {
        val live = jobs.liveCounts()
        val latest = results.latest()
        return companies
            .all()
            .sortedWith(compareBy<TrackedCompany> { !it.tracked }.thenBy { it.name.lowercase() })
            .map { CompanyHealth(it, live[it.id] ?: 0, latest[it.id]) }
    }

    override fun track(
        name: String,
        source: SourceType,
        boardToken: String,
    ): TrackedCompany {
        val known = companies.findByBoard(source, boardToken)
        if (known != null && known.tracked) throw CompanyAlreadyTracked(source, boardToken)
        val company = known?.trackedAgain(name) ?: TrackedCompany(name = name, source = source, boardToken = boardToken)
        val board = boards[source] ?: throw NoJobBoard(source)
        board.fetch(company)
        return companies.save(company).also(queue::queue)
    }

    override fun stop(id: Long): TrackedCompany {
        val company = companies.find(id) ?: throw TrackedCompanyNotFound(id)
        if (!company.tracked) return company
        val now = clock.instant()
        val closed = JobReconciler.close(jobs.forCompany(id), now)
        if (closed.isNotEmpty()) jobs.saveAll(closed)
        return companies.save(company.untracked(now))
    }

    override fun crawl(id: Long) {
        val company = companies.find(id) ?: throw TrackedCompanyNotFound(id)
        if (!company.tracked) throw CompanyNotTracked(id)
        queue.queue(company)
    }
}
