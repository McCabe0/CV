package com.skill2career.application.job

import com.skill2career.application.profile.ProfileStore
import com.skill2career.domain.job.JobFilter
import com.skill2career.domain.job.JobPage
import com.skill2career.domain.job.Matching
import com.skill2career.domain.profile.OwnerId

/**
 * The live jobs matching what a candidate typed, best text match first, a page at a time: any job, not
 * only those fitting their skills, and with no profile needed. Each says which of their skills it asks
 * for, when they have a profile. It reads our copy of the jobs only, so it never touches a board.
 */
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
        return JobPage(found.jobs.map { Matching.matchOf(skills, it) }, page, found.total)
    }
}
