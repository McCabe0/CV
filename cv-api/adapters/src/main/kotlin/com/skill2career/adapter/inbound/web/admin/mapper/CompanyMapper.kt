package com.skill2career.adapter.inbound.web.admin.mapper

import com.skill2career.adapter.inbound.web.admin.dto.SourceTypeDto
import com.skill2career.adapter.inbound.web.admin.dto.response.CompanyResponse
import com.skill2career.adapter.inbound.web.admin.dto.response.CrawlResponse
import com.skill2career.application.job.model.CompanyHealth
import com.skill2career.domain.job.model.CrawlResult
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

/** A tracked company and its crawls, as the admin zone sees them. */
object CompanyMapper {
    fun toResponse(health: CompanyHealth): CompanyResponse {
        val company = health.company
        return CompanyResponse(
            id = company.id!!,
            name = company.name,
            source = toDto(company.source),
            boardToken = company.boardToken,
            tracked = company.tracked,
            untrackedAt = company.untrackedAt,
            liveJobs = health.liveJobs,
            lastCrawl = health.lastCrawl?.let(::toResponse),
        )
    }

    /** A company just tracked or untracked: no live jobs, as it has none or they just closed, and its last crawl not read. */
    fun toResponse(company: TrackedCompany) = toResponse(CompanyHealth(company, 0, null))

    fun toResponse(result: CrawlResult) =
        CrawlResponse(result.at, result.outcome.name, result.found, result.added, result.closed, result.error)

    fun toDomain(source: SourceTypeDto) = SourceType.valueOf(source.name)

    fun toDto(source: SourceType) = SourceTypeDto.valueOf(source.name)
}
