package com.skill2career.adapter.inbound.web.admin.dto.response

import com.skill2career.adapter.inbound.web.admin.dto.SourceTypeDto
import com.skill2career.application.job.model.CompanyHealth
import com.skill2career.domain.job.model.TrackedCompany
import java.time.Instant

data class CompanyResponse(
    val id: Long,
    val name: String,
    val source: SourceTypeDto,
    val boardToken: String,
    val tracked: Boolean,
    /** When an admin stopped tracking it; absent while tracked. */
    val untrackedAt: Instant?,
    val liveJobs: Int,
    /** Its latest crawl; absent before its first. */
    val lastCrawl: CrawlResponse?,
)
