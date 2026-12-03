package com.skill2career.adapter.outbound.persistence.job.mapper

import com.skill2career.adapter.outbound.persistence.job.entity.JobEntity
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.JobPosting

/** Translates between the [JobEntity] table row and the domain's [Job]: the domain never sees the row. */
object JobEntityMapper {
    fun toDomain(entity: JobEntity): Job =
        Job(
            id = entity.id,
            companyId = entity.companyId,
            source = entity.source,
            posting = JobPosting(entity.externalId, entity.title, entity.location, entity.description, entity.applyUrl, entity.workplace),
            firstSeenAt = entity.firstSeenAt,
            inactiveSince = entity.inactiveSince,
        )

    fun toEntity(job: Job): JobEntity =
        JobEntity(
            id = job.id,
            companyId = job.companyId,
            source = job.source,
            externalId = job.posting.externalId,
            title = job.posting.title,
            location = job.posting.location,
            description = job.posting.description,
            applyUrl = job.posting.applyUrl,
            workplace = job.posting.workplace,
            firstSeenAt = job.firstSeenAt,
            inactiveSince = job.inactiveSince,
        )
}
