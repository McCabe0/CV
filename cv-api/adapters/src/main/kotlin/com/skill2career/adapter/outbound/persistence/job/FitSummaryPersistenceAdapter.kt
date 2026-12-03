package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.messaging.outbox.OutboxWriter
import com.skill2career.adapter.outbound.persistence.job.entity.FitSummaryEntity
import com.skill2career.adapter.outbound.persistence.job.mapper.FitSummaryEntityMapper
import com.skill2career.adapter.outbound.persistence.job.repository.FitSummaryRepository
import com.skill2career.application.job.port.outbound.FitSummaryPort
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [FitSummaryPort] port, on postgres. A summary and its queued work are saved together, or neither. */
@Repository
@Transactional
class FitSummaryPersistenceAdapter(
    private val repo: FitSummaryRepository,
    private val outbox: OutboxWriter,
) : FitSummaryPort {
    override fun save(
        summary: FitSummary,
        queueWork: Boolean,
    ): FitSummary {
        val entity = FitSummaryEntityMapper.toEntity(summary)
        summary.id?.let { id -> repo.findById(id).ifPresent { entity.createdAt = it.createdAt } }
        val saved = FitSummaryEntityMapper.toDomain(repo.save(entity))
        if (queueWork) outbox.fit(saved.id!!)
        return saved
    }

    @Transactional(readOnly = true)
    override fun find(id: Long): FitSummary? = repo.findById(id).map(FitSummaryEntityMapper::toDomain).orElse(null)

    @Transactional(readOnly = true)
    override fun find(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary? = repo.findByOwnerIdAndJobId(ownerId.value, jobId)?.let(FitSummaryEntityMapper::toDomain)
}
