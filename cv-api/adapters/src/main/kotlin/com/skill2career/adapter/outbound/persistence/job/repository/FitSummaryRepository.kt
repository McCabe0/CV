package com.skill2career.adapter.outbound.persistence.job.repository

import com.skill2career.adapter.outbound.persistence.job.entity.FitSummaryEntity
import org.springframework.data.jpa.repository.JpaRepository

interface FitSummaryRepository : JpaRepository<FitSummaryEntity, Long> {
    fun findByOwnerIdAndJobId(
        ownerId: String,
        jobId: Long,
    ): FitSummaryEntity?
}
