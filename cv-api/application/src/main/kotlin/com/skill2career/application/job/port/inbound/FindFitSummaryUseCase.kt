package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId

/** A candidate's own summary of a job. Another's is not found, so its existence is not given away. */
interface FindFitSummaryUseCase {
    fun find(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary
}
