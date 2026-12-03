package com.skill2career.adapter.outbound.persistence.job.mapper

import com.skill2career.adapter.outbound.persistence.job.entity.TrackedCompanyEntity
import com.skill2career.domain.job.model.TrackedCompany

/** Translates between the [TrackedCompanyEntity] table row and the domain's [TrackedCompany]: the domain never sees the row. */
object TrackedCompanyEntityMapper {
    fun toDomain(entity: TrackedCompanyEntity): TrackedCompany =
        TrackedCompany(entity.id, entity.name, entity.source, entity.boardToken, entity.untrackedAt)

    fun toEntity(company: TrackedCompany): TrackedCompanyEntity =
        TrackedCompanyEntity(company.id, company.name, company.source, company.boardToken, company.untrackedAt)
}
