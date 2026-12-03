package com.skill2career.adapter.outbound.persistence.job.repository

import com.skill2career.adapter.outbound.persistence.job.entity.CrawlResultEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CrawlResultRepository : JpaRepository<CrawlResultEntity, Long>
