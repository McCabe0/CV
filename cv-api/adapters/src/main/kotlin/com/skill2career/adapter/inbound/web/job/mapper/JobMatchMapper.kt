package com.skill2career.adapter.inbound.web.job.mapper

import com.skill2career.adapter.inbound.web.job.dto.response.JobMatchResponse
import com.skill2career.adapter.inbound.web.job.dto.response.JobPageResponse
import com.skill2career.domain.job.model.JobMatch
import com.skill2career.domain.job.model.JobPage

/** A page of jobs, as the api gives it. */
object JobMatchMapper {
    fun toResponse(page: JobPage) =
        JobPageResponse(
            jobs = page.jobs.map(::toResponse),
            page = page.page,
            pageSize = JobPage.SIZE,
            total = page.total,
            totalPages = page.totalPages,
        )

    fun toResponse(match: JobMatch): JobMatchResponse {
        val posting = match.job.posting
        return JobMatchResponse(
            id = match.job.id!!,
            title = posting.title,
            company = match.company,
            location = posting.location,
            workplace = posting.workplace?.name,
            applyUrl = posting.applyUrl,
            matchedSkills = match.matchedSkills,
            firstSeenAt = match.job.firstSeenAt,
        )
    }
}
