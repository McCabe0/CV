package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId

/** Where summaries are kept: one per candidate and job. A driven port: an adapter implements it. */
interface FitSummaryPort {
    /**
     * Saves the summary. With [queueWork], it is also queued for the cv-worker, in the same save: both
     * happen, or neither.
     */
    fun save(
        summary: FitSummary,
        queueWork: Boolean = false,
    ): FitSummary

    fun find(id: Long): FitSummary?

    fun find(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary?
}
