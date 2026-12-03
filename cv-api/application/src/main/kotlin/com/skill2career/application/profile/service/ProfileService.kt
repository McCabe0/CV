package com.skill2career.application.profile.service

import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.inbound.FindProfileUseCase
import com.skill2career.application.profile.port.inbound.SaveProfileUseCase
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile

class ProfileService(
    private val profiles: ProfilePort,
) : FindProfileUseCase,
    SaveProfileUseCase {
    override fun find(ownerId: OwnerId): Profile = profiles.findByOwner(ownerId) ?: throw ProfileNotFound(ownerId)

    override fun save(profile: Profile): Profile {
        val stored = profiles.findByOwner(profile.ownerId)
        return profiles.save(profile.copy(id = stored?.id, facts = stored?.facts.orEmpty()))
    }
}
