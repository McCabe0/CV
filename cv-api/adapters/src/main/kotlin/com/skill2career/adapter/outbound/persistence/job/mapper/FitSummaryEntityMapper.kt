package com.skill2career.adapter.outbound.persistence.job.mapper

import com.skill2career.adapter.outbound.persistence.job.entity.FitSummaryEntity
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId

/** Translates between the [FitSummaryEntity] table row and the domain's [FitSummary]: the domain never sees the row. */
object FitSummaryEntityMapper {
    fun toDomain(entity: FitSummaryEntity): FitSummary =
        FitSummary(entity.id, OwnerId(entity.ownerId), entity.jobId, entity.status, entity.text, entity.failure)

    fun toEntity(summary: FitSummary): FitSummaryEntity =
        FitSummaryEntity(
            id = summary.id,
            ownerId = summary.ownerId.value,
            jobId = summary.jobId,
            status = summary.status,
            text = summary.text,
            failure = summary.failure,
        )
}
