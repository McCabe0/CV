package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.job.mapper.JobEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.JobRepository
import com.skill2career.adapter.outbound.persistence.job.repository.TrackedCompanyRepository
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.domain.job.model.ListedJob
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [ListedJobPort] port, on postgres: a job, active or not, with its company's name. */
@Repository
@Transactional(readOnly = true)
class ListedJobPersistenceAdapter(
    private val jobs: JobRepository,
    private val companies: TrackedCompanyRepository,
) : ListedJobPort {
    override fun find(id: Long): ListedJob? {
        val job = jobs.findById(id).orElse(null) ?: return null
        val company = companies.findById(job.companyId).orElse(null) ?: return null
        return ListedJob(JobEntityMapper.toDomain(job), company.name)
    }
}
