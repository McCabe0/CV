package com.skill2career.adapter.outbound.persistence.cv

import com.skill2career.adapter.outbound.messaging.outbox.OutboxWriter
import com.skill2career.adapter.outbound.persistence.cv.entity.CvRequestEntity
import com.skill2career.adapter.outbound.persistence.cv.mapper.CvRequestEntityMapper
import com.skill2career.adapter.outbound.persistence.cv.repository.CvRequestRepository
import com.skill2career.application.cv.model.CvRequestSummary
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
@Transactional
class CvRequestPersistenceAdapter(
    private val repo: CvRequestRepository,
    private val outbox: OutboxWriter,
) : CvRequestPort {
    override fun save(
        request: CvRequest,
        queueWork: Boolean,
    ): CvRequest {
        val entity = CvRequestEntityMapper.toEntity(request)
        request.id?.let { id -> repo.findById(id).ifPresent { entity.createdAt = it.createdAt } }
        val saved = CvRequestEntityMapper.toDomain(repo.save(entity))
        if (queueWork) outbox.cvWork(saved.id!!)
        outbox.cvProgress(saved.id!!)
        return saved
    }

    @Transactional(readOnly = true)
    override fun find(id: Long): CvRequest? = repo.findById(id).map(CvRequestEntityMapper::toDomain).orElse(null)

    override fun delete(id: Long) = repo.deleteById(id)

    @Transactional(readOnly = true)
    override fun summariesFor(
        ownerId: OwnerId,
        limit: Int,
    ): List<CvRequestSummary> = repo.summariesFor(ownerId.value, PageRequest.of(0, limit))
}
