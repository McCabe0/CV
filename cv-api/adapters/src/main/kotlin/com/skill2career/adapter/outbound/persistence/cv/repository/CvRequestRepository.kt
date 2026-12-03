package com.skill2career.adapter.outbound.persistence.cv.repository

import com.skill2career.adapter.outbound.persistence.cv.entity.CvRequestEntity
import com.skill2career.application.cv.model.CvRequestSummary
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface CvRequestRepository : JpaRepository<CvRequestEntity, Long> {
    @Query(
        """
        select new com.skill2career.application.cv.model.CvRequestSummary(r.id, r.status, r.jobId, r.createdAt)
        from CvRequestEntity r
        where r.ownerId = :ownerId
        order by r.createdAt desc, r.id desc
        """,
    )
    fun summariesFor(
        ownerId: String,
        page: Pageable,
    ): List<CvRequestSummary>
}
