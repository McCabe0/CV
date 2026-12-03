package com.skill2career.application.cv.port.inbound

import com.skill2career.domain.profile.model.OwnerId

interface DeleteCvRequestUseCase {
    fun delete(
        ownerId: OwnerId,
        id: Long,
    )
}
