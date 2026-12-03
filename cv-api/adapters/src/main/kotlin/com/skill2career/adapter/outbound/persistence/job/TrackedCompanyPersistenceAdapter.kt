package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.job.entity.TrackedCompanyEntity
import com.skill2career.adapter.outbound.persistence.job.mapper.TrackedCompanyEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.TrackedCompanyRepository
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [TrackedCompanyPort] port, on postgres. One board is tracked once: a second is refused. */
@Repository
@Transactional(readOnly = true)
class TrackedCompanyPersistenceAdapter(
    private val repo: TrackedCompanyRepository,
) : TrackedCompanyPort {
    override fun all(): List<TrackedCompany> = repo.findAll().sortedBy { it.id }.map(TrackedCompanyEntityMapper::toDomain)

    override fun find(id: Long): TrackedCompany? = repo.findById(id).map(TrackedCompanyEntityMapper::toDomain).orElse(null)

    override fun findByBoard(
        source: SourceType,
        boardToken: String,
    ): TrackedCompany? = repo.findBySourceAndBoardToken(source, boardToken)?.let(TrackedCompanyEntityMapper::toDomain)

    /** Flushed at once, so a board already tracked fails here, not later at commit. */
    @Transactional
    override fun save(company: TrackedCompany): TrackedCompany =
        TrackedCompanyEntityMapper.toDomain(repo.saveAndFlush(TrackedCompanyEntityMapper.toEntity(company)))
}
