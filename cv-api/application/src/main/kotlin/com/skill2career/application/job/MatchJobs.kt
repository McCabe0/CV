package com.skill2career.application.job

import com.skill2career.application.profile.ProfileNotFound
import com.skill2career.application.profile.ProfileStore
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.job.service.JobMatcher
import com.skill2career.domain.profile.model.OwnerId

class MatchJobs(
    private val profiles: ProfileStore,
    private val index: JobIndex,
) {
    fun match(
        owner: OwnerId,
        filter: JobFilter,
        page: Int = 1,
    ): JobPage {
        val profile = profiles.findByOwner(owner) ?: throw ProfileNotFound(owner)
        val candidates = index.search(profile.skills, filter, CANDIDATES)
        return JobPage.of(JobMatcher.rank(profile.skills, candidates), page)
    }

    companion object {
        const val CANDIDATES = 200
    }
}
