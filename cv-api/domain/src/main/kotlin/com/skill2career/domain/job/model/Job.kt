package com.skill2career.domain.job.model

import java.time.Instant

/** Our copy of a posting. Once its board stops listing it, it is inactive and never matched. */
data class Job(
    val id: Long? = null,
    val companyId: Long,
    val source: SourceType,
    val posting: JobPosting,
    val firstSeenAt: Instant,
    val inactiveSince: Instant? = null,
) {
    val active: Boolean get() = inactiveSince == null
}
