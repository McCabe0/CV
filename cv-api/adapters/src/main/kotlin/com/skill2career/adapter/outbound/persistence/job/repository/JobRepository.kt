package com.skill2career.adapter.outbound.persistence.job.repository

import com.skill2career.adapter.outbound.persistence.job.entity.JobEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface JobRepository : JpaRepository<JobEntity, Long> {
    fun findByCompanyId(companyId: Long): List<JobEntity>

    @Query("SELECT j.companyId AS companyId, count(j) AS jobs FROM JobEntity j WHERE j.inactiveSince IS NULL GROUP BY j.companyId")
    fun liveCounts(): List<LiveCount>
}
