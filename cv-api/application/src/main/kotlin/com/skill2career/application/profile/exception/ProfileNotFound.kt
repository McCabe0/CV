package com.skill2career.application.profile.exception

import com.skill2career.domain.profile.model.OwnerId

class ProfileNotFound(
    ownerId: OwnerId,
) : RuntimeException("no profile for owner ${ownerId.value}")
