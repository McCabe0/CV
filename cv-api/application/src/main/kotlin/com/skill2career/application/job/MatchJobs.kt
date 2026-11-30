package com.skill2career.application.job

import com.skill2career.application.profile.ProfileNotFound
import com.skill2career.application.profile.ProfileStore
import com.skill2career.domain.job.JobFilter
import com.skill2career.domain.job.JobPage
import com.skill2career.domain.job.Matching
import com.skill2career.domain.profile.OwnerId

/**
 * The jobs that fit a candidate's skills, best first, a page at a time. The index finds the jobs
 * mentioning any of their skills; the domain's rule ranks them. It reads our copy of the jobs only, so it
 * never touches a board.
 */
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
        return JobPage.of(Matching.rank(profile.skills, candidates), page)
    }

    companion object {
        /** How many of the index's best text matches are ranked: every match is on one page or another. */
        const val CANDIDATES = 200
    }
}
