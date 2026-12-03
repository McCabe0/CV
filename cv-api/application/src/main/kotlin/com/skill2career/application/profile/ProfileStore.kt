package com.skill2career.application.profile

import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile

/** Where profiles are kept. A driven port: an adapter implements it. */
interface ProfileStore {
    fun findByOwner(ownerId: OwnerId): Profile?

    fun save(profile: Profile): Profile
}
