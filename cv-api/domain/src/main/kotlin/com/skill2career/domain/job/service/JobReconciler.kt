package com.skill2career.domain.job.service

import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.TrackedCompany
import java.time.Instant

object JobReconciler {
    /**
     * What a crawl of [company]'s board changes: the jobs to save so our copy matches what the board
     * [listed] [at] that moment. New postings are added, changed ones updated, and those no longer listed
     * marked inactive. A job listed again is active again. Unchanged jobs are left out, so nothing is
     * saved for them.
     */
    fun reconcile(
        company: TrackedCompany,
        stored: List<Job>,
        listed: List<JobPosting>,
        at: Instant,
    ): List<Job> {
        val companyId = requireNotNull(company.id) { "only a saved company is crawled" }
        val postings = listed.distinctBy { it.externalId }
        val byExternalId = stored.associateBy { it.posting.externalId }

        val current =
            postings.map { posting ->
                byExternalId[posting.externalId]?.copy(posting = posting, inactiveSince = null)
                    ?: Job(companyId = companyId, source = company.source, posting = posting, firstSeenAt = at)
            }
        val gone =
            stored
                .filter { job -> job.active && postings.none { it.externalId == job.posting.externalId } }
                .map { it.copy(inactiveSince = at) }

        val unchanged = stored.toSet()
        return (current + gone).filter { it !in unchanged }
    }

    /** The live jobs among [stored], closed [at] that moment: what to save when a company is untracked. */
    fun close(
        stored: List<Job>,
        at: Instant,
    ): List<Job> = stored.filter { it.active }.map { it.copy(inactiveSince = at) }
}
