package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.job.entity.JobEntity
import com.skill2career.adapter.outbound.persistence.job.mapper.JobEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.JobRepository
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.domain.job.model.Job
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [JobPort] port, on postgres. A crawl's changes are saved in one transaction: all, or none. */
@Repository
@Transactional
class JobPersistenceAdapter(
    private val repo: JobRepository,
) : JobPort {
    @Transactional(readOnly = true)
    override fun forCompany(companyId: Long): List<Job> = repo.findByCompanyId(companyId).map(JobEntityMapper::toDomain)

    @Transactional(readOnly = true)
    override fun find(id: Long): Job? = repo.findById(id).map(JobEntityMapper::toDomain).orElse(null)

    override fun saveAll(jobs: List<Job>) {
        repo.saveAll(jobs.map(JobEntityMapper::toEntity))
    }

    @Transactional(readOnly = true)
    override fun liveCounts(): Map<Long, Int> = repo.liveCounts().associate { it.companyId to it.jobs.toInt() }
}
