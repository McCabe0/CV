package com.skill2career.domain.job.model

import java.time.Instant

/**
 * A company whose job board is crawled: which system it uses, and its name on that system. An admin can
 * stop tracking it: it is kept, so the CVs and summaries for its jobs keep them, but no longer crawled.
 */
data class TrackedCompany(
    val id: Long? = null,
    val name: String,
    val source: SourceType,
    val boardToken: String,
    val untrackedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "a company needs a name" }
        require(boardToken.isNotBlank()) { "a company needs its board token" }
    }

    val tracked: Boolean get() = untrackedAt == null

    fun untracked(at: Instant): TrackedCompany = copy(untrackedAt = at)

    /** Tracked again, under the [name] the admin gives it now. */
    fun trackedAgain(name: String): TrackedCompany = copy(name = name, untrackedAt = null)
}
