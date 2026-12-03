package com.skill2career.application.cv.port.outbound

import com.skill2career.application.cv.model.CvRequestSummary
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId

interface CvRequestPort {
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
