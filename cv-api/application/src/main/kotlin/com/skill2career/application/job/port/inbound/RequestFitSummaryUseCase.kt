package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId

/**
 * A candidate asks why a listed job fits them. The first ask queues it to be written; later asks give
 * the same summary, so it is written once. A failed one is written afresh.
 */
interface RequestFitSummaryUseCase {
    fun request(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary
}
