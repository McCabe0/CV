package com.skill2career.application.cv.port.inbound

import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId

interface RequestCvUseCase {
    fun request(
        ownerId: OwnerId,
        jobId: Long? = null,
    ): CvRequest
}
