package com.skill2career.application.job.port.outbound

import com.skill2career.application.job.model.FoundJobs
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.job.service.JobMatcher

// Hand written fakes of the job ports, for any module's tests.

/** Finds what the real index would, in the order held: active, accepted, mentioning a term. */
class FakeJobIndexPort : JobIndexPort {
    private val held = mutableListOf<ListedJob>()

    class Search(
        val terms: List<String>,
        val filter: JobFilter,
    )

    val searches = mutableListOf<Search>()

    fun holds(vararg jobs: ListedJob) {
        held += jobs
    }

    class Find(
        val text: String,
        val filter: JobFilter,
        val offset: Int,
        val limit: Int,
    )

    val finds = mutableListOf<Find>()

    override fun search(
        terms: List<String>,
        filter: JobFilter,
        limit: Int,
    ): List<ListedJob> {
        searches += Search(terms.toList(), filter)
        return live(filter)
            .filter { (job) -> terms.any { JobMatcher.mentions(textOf(job), it) } }
            .take(limit)
    }

    /** Like the real index's search: every word typed must be mentioned. */
    override fun find(
        text: String,
        filter: JobFilter,
        offset: Int,
        limit: Int,
    ): FoundJobs {
        finds += Find(text, filter, offset, limit)
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val found = live(filter).filter { (job) -> words.all { JobMatcher.mentions(textOf(job), it) } }
        return FoundJobs(found.drop(offset).take(limit), found.size)
    }

    private fun live(filter: JobFilter) = held.filter { (job) -> job.active && filter.accepts(job.posting) }

    private fun textOf(job: Job) = job.posting.title + "\n" + job.posting.description
}
