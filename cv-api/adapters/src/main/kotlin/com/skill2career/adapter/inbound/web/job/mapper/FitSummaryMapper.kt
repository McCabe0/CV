package com.skill2career.adapter.inbound.web.job.mapper

import com.skill2career.adapter.inbound.web.job.dto.response.FitSummaryResponse
import com.skill2career.domain.job.model.FitSummary

/** Why a job fits, as the api gives it. */
object FitSummaryMapper {
    fun toResponse(summary: FitSummary) = FitSummaryResponse(summary.jobId, summary.status.name, summary.text, summary.failure)
}
