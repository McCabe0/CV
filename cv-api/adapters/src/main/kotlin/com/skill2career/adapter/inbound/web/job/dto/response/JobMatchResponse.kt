package com.skill2career.adapter.inbound.web.job.dto.response

import com.skill2career.domain.job.model.JobMatch
import java.time.Instant

data class JobMatchResponse(
    val id: Long,
    val title: String,
    val company: String,
    val location: String?,
    /** REMOTE, HYBRID or ONSITE; null when the board does not say. */
    val workplace: String?,
    /** The company's own page for the job. */
    val applyUrl: String,
    /** The candidate's skills the job asks for: maybe none, for a job they searched for. */
    val matchedSkills: List<String>,
    val firstSeenAt: Instant,
)
