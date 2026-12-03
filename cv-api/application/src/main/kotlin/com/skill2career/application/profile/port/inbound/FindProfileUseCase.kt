package com.skill2career.application.profile.port.inbound

import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile

interface FindProfileUseCase {
    fun find(ownerId: OwnerId): Profile
}
