package com.skill2career.adapter.inbound.web.admin.dto.response

import com.skill2career.domain.job.model.CrawlResult
import java.time.Instant

data class CrawlResponse(
    val at: Instant,
    /** WORKED; FAILED, and to be tried again; or PARKED until the next day's crawl. */
    val outcome: String,
    val found: Int,
    val added: Int,
    val closed: Int,
    /** Why it failed; absent when it worked. */
    val error: String?,
)
