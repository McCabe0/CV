package com.skill2career.adapter.outbound.persistence.job.repository

import com.skill2career.adapter.outbound.persistence.job.entity.TrackedCompanyEntity
import com.skill2career.domain.job.model.SourceType
import org.springframework.data.jpa.repository.JpaRepository

interface TrackedCompanyRepository : JpaRepository<TrackedCompanyEntity, Long> {
    fun findBySourceAndBoardToken(
        source: SourceType,
        boardToken: String,
    ): TrackedCompanyEntity?
}
