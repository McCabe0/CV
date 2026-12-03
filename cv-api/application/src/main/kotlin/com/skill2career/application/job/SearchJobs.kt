package com.skill2career.application.job

import com.skill2career.application.profile.ProfileStore
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.job.service.JobMatcher
import com.skill2career.domain.profile.model.OwnerId

class SearchJobs(
    private val profiles: ProfileStore,
    private val index: JobIndex,
) {
    fun search(
        owner: OwnerId,
        text: String,
        filter: JobFilter,
        page: Int = 1,
    ): JobPage {
        val offset = JobPage.offset(page)
        val typed = text.trim().ifEmpty { return JobPage(emptyList(), page, 0) }
        val found = index.find(typed, filter, offset, JobPage.SIZE)
        val skills: List<String> = profiles.findByOwner(owner)?.skills ?: emptyList()
        return JobPage(found.jobs.map { JobMatcher.matchOf(skills, it) }, page, found.total)
    }
}
