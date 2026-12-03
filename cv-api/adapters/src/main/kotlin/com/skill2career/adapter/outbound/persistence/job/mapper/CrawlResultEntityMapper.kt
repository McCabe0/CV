package com.skill2career.adapter.outbound.persistence.job.mapper

import com.skill2career.adapter.outbound.persistence.job.entity.CrawlResultEntity
import com.skill2career.domain.job.model.CrawlResult

/** Translates between the [CrawlResultEntity] table row and the domain's [CrawlResult]: the domain never sees the row. */
object CrawlResultEntityMapper {
    /** The longest error kept, so one board's stack trace cannot fill the table. */
    const val ERROR_CHARS = 1_000

    fun toDomain(entity: CrawlResultEntity): CrawlResult =
        CrawlResult(entity.companyId, entity.at, entity.outcome, entity.found, entity.added, entity.closed, entity.error)

    fun toEntity(result: CrawlResult): CrawlResultEntity =
        CrawlResultEntity(
            companyId = result.companyId,
            at = result.at,
            outcome = result.outcome,
            found = result.found,
            added = result.added,
            closed = result.closed,
            error = result.error?.take(ERROR_CHARS),
        )
}
