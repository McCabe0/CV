package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.job.entity.CrawlResultEntity
import com.skill2career.adapter.outbound.persistence.job.mapper.CrawlResultEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.CrawlResultRepository
import com.skill2career.application.job.port.outbound.CrawlResultPort
import com.skill2career.domain.job.model.CrawlResult
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [CrawlResultPort] port, on postgres: one row per company, its latest crawl. */
@Repository
@Transactional
class CrawlResultPersistenceAdapter(
    private val repo: CrawlResultRepository,
) : CrawlResultPort {
    override fun record(result: CrawlResult) {
        repo.save(CrawlResultEntityMapper.toEntity(result))
    }

    @Transactional(readOnly = true)
    override fun latest(): Map<Long, CrawlResult> = repo.findAll().associate { it.companyId to CrawlResultEntityMapper.toDomain(it) }
}
