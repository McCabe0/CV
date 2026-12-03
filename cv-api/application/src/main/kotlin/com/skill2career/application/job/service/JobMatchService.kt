package com.skill2career.application.job.service

import com.skill2career.application.job.port.inbound.MatchJobsUseCase
import com.skill2career.application.job.port.inbound.SearchJobsUseCase
import com.skill2career.application.job.port.outbound.JobIndexPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.job.service.JobMatcher
import com.skill2career.domain.profile.model.OwnerId

/** How a candidate finds jobs, in the jobs zone: matched to their skills, or searched for. */
class JobMatchService(
    private val profiles: ProfilePort,
    private val index: JobIndexPort,
) : MatchJobsUseCase,
    SearchJobsUseCase {
    override fun match(
        owner: OwnerId,
        filter: JobFilter,
        page: Int,
    ): JobPage {
        val profile = profiles.findByOwner(owner) ?: throw ProfileNotFound(owner)
        val candidates = index.search(profile.skills, filter, CANDIDATES)
        return JobPage.of(JobMatcher.rank(profile.skills, candidates), page)
    }

    override fun search(
        owner: OwnerId,
        text: String,
        filter: JobFilter,
        page: Int,
    ): JobPage {
        val offset = JobPage.offset(page)
        val typed = text.trim().ifEmpty { return JobPage(emptyList(), page, 0) }
        val found = index.find(typed, filter, offset, JobPage.SIZE)
        val skills: List<String> = profiles.findByOwner(owner)?.skills ?: emptyList()
        return JobPage(found.jobs.map { JobMatcher.matchOf(skills, it) }, page, found.total)
    }

    companion object {
        const val CANDIDATES = 200
    }
}
