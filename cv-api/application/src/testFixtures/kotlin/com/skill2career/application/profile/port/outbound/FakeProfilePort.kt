package com.skill2career.application.profile.port.outbound

import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile

/** A hand written fake of the port, for any module's tests. */
class FakeProfilePort : ProfilePort {
    private val profiles = mutableMapOf<Long, Profile>()
    private var nextId = 1L

    override fun findByOwner(ownerId: OwnerId): Profile? = profiles.values.firstOrNull { it.ownerId == ownerId }

    override fun save(profile: Profile): Profile {
        val saved = if (profile.id == null) profile.copy(id = nextId++) else profile
        profiles[saved.id!!] = saved
        return saved
    }

    fun count(): Int = profiles.size
}
