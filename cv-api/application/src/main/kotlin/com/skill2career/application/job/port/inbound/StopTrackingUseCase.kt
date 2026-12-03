package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.TrackedCompany

/**
 * Stops tracking a company: it is no longer crawled, and its live jobs are closed at once, so nobody is
 * matched to them. The company and its jobs are kept, so CVs and summaries for them still have them.
 */
interface StopTrackingUseCase {
    fun stop(id: Long): TrackedCompany
}
