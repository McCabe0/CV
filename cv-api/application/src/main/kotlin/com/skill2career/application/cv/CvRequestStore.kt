package com.skill2career.application.cv

import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.profile.model.OwnerId
import java.time.Instant

interface CvRequestStore {
    fun save(
        request: CvRequest,
        queueWork: Boolean = false,
    ): CvRequest

    fun find(id: Long): CvRequest?

    fun delete(id: Long)

    fun summariesFor(
        ownerId: OwnerId,
        limit: Int,
    ): List<CvRequestSummary>
}

data class CvRequestSummary(
    val id: Long,
    val status: CvStatus,
    val jobId: Long?,
    val createdAt: Instant,
)

class CvRequestNotFound(
    id: Long,
) : RuntimeException("no CV request $id")

class CvRequestNotFinished(
    id: Long,
) : RuntimeException("CV request $id is not finished yet")

internal fun CvRequestStore.findOwned(
    ownerId: OwnerId,
    id: Long,
): CvRequest = find(id)?.takeIf { it.ownerId == ownerId } ?: throw CvRequestNotFound(id)
