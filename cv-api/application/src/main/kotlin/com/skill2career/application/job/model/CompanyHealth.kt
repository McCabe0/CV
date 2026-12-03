package com.skill2career.application.job.model

import com.skill2career.domain.job.model.CrawlResult
import com.skill2career.domain.job.model.TrackedCompany

/** A company as the admin zone shows it: its live jobs, and how its last crawl went, if it has had one. */
data class CompanyHealth(
    val company: TrackedCompany,
    val liveJobs: Int,
    val lastCrawl: CrawlResult?,
)
