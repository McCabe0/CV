package com.skill2career.application.job.port.outbound

import com.skill2career.application.job.model.FoundJobs
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.ListedJob

/** Searches our copy of the jobs, never the boards. */
interface JobIndexPort {
    /**
     * Up to [limit] active jobs that [filter] accepts and that mention any of the [terms], best text
     * match first.
     */
    fun search(
        terms: List<String>,
        filter: JobFilter,
        limit: Int,
    ): List<ListedJob>

    /**
     * The active jobs that [filter] accepts and that match what a candidate typed, as a web search engine
     * reads it: every word, unless they say "or". Best text match first, [limit] of them after the first
     * [offset], and how many match in all.
     */
    fun find(
        text: String,
        filter: JobFilter,
        offset: Int,
        limit: Int,
    ): FoundJobs
}
