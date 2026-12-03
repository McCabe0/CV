package com.skill2career.application.profile.port.outbound

import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile

/** Where profiles are kept. A driven port: an adapter implements it. */
interface ProfilePort {
    fun findByOwner(ownerId: OwnerId): Profile?

    fun save(profile: Profile): Profile
}
