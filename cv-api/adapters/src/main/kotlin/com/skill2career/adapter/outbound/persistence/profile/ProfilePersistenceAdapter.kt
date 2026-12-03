package com.skill2career.adapter.outbound.persistence.profile

import com.skill2career.adapter.outbound.persistence.profile.entity.ProfileEntity
import com.skill2career.adapter.outbound.persistence.profile.mapper.ProfileEntityMapper
import com.skill2career.adapter.outbound.persistence.profile.repository.ProfileRepository
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/** The [ProfilePort] port, on postgres. */
@Repository
@Transactional
class ProfilePersistenceAdapter(
    private val repo: ProfileRepository,
) : ProfilePort {
    @Transactional(readOnly = true)
    override fun findByOwner(ownerId: OwnerId): Profile? = repo.findByOwnerId(ownerId.value)?.let(ProfileEntityMapper::toDomain)

    override fun save(profile: Profile): Profile {
        val entity = ProfileEntityMapper.toEntity(profile)
        profile.id?.let { id -> repo.findById(id).ifPresent { entity.createdAt = it.createdAt } }
        return ProfileEntityMapper.toDomain(repo.save(entity))
    }
}
