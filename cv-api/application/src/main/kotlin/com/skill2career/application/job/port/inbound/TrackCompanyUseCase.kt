package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

/**
 * Tracks a company's board, once it answers, so a wrong token is refused rather than failing every day,
 * and queues its first crawl at once. A board tracked before, then stopped, is tracked again under the
 * name given now, so its jobs and history stay with it.
 */
interface TrackCompanyUseCase {
    fun track(
        name: String,
        source: SourceType,
        boardToken: String,
    ): TrackedCompany
}
