package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

/** The companies whose boards are crawled, and those no longer tracked. The admin zone keeps the list. */
interface TrackedCompanyPort {
    fun all(): List<TrackedCompany>

    fun find(id: Long): TrackedCompany?

    /** The company with this board, tracked or not; null when there is none. */
    fun findByBoard(
        source: SourceType,
        boardToken: String,
    ): TrackedCompany?

    fun save(company: TrackedCompany): TrackedCompany
}
