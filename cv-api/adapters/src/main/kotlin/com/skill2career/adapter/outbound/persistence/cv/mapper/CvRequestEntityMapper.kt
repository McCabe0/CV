package com.skill2career.adapter.outbound.persistence.cv.mapper

import com.skill2career.adapter.outbound.persistence.cv.entity.CvRequestEntity
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId

/** Translates between the [CvRequestEntity] table row and the domain's [CvRequest]: the domain never sees the row. */
object CvRequestEntityMapper {
    fun toDomain(entity: CvRequestEntity): CvRequest =
        CvRequest(
            id = entity.id,
            ownerId = OwnerId(entity.ownerId),
            status = entity.status,
            questions = entity.questions,
            answers = entity.answers,
            rounds = entity.rounds,
            cv = entity.cv,
            failure = entity.failure,
            jobId = entity.jobId,
        )

    fun toEntity(request: CvRequest): CvRequestEntity =
        CvRequestEntity(
            id = request.id,
            ownerId = request.ownerId.value,
            status = request.status,
            questions = request.questions,
            answers = request.answers,
            rounds = request.rounds,
            cv = request.cv,
            failure = request.failure,
            jobId = request.jobId,
        )
}
