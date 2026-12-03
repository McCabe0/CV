package com.skill2career.domain.job.model

import java.time.Instant

/** One crawl of a company's board, as the admin zone shows it: when, how it went, and what changed. */
data class CrawlResult(
    val companyId: Long,
    val at: Instant,
    val outcome: CrawlOutcome,
    val found: Int = 0,
    val added: Int = 0,
    val closed: Int = 0,
    val error: String? = null,
) {
    init {
        require(found >= 0 && added >= 0 && closed >= 0) { "a crawl counts jobs from zero" }
        require((outcome == CrawlOutcome.WORKED) == (error == null)) { "a crawl fails with a reason, and only then" }
        require(error == null || error.isNotBlank()) { "a failed crawl says why" }
    }

    companion object {
        /** The board listed [found] postings, and saving them [changed] these jobs. */
        fun worked(
            companyId: Long,
            at: Instant,
            found: Int,
            changed: List<Job>,
        ) = CrawlResult(
            companyId = companyId,
            at = at,
            outcome = CrawlOutcome.WORKED,
            found = found,
            added = changed.count { it.id == null },
            closed = changed.count { it.inactiveSince == at },
        )

        fun failed(
            companyId: Long,
            at: Instant,
            error: String,
        ) = CrawlResult(companyId, at, CrawlOutcome.FAILED, error = error)

        fun parked(
            companyId: Long,
            at: Instant,
            error: String,
        ) = CrawlResult(companyId, at, CrawlOutcome.PARKED, error = error)
    }
}
