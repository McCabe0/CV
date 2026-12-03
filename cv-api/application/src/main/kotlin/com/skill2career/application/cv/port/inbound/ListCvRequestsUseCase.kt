package com.skill2career.application.cv.port.inbound

import com.skill2career.application.cv.model.CvListing
import com.skill2career.domain.profile.model.OwnerId

interface ListCvRequestsUseCase {
    fun list(ownerId: OwnerId): List<CvListing>

    companion object {
        const val LIMIT = 50
    }
}
