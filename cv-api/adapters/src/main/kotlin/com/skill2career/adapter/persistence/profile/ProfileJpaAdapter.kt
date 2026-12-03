package com.skill2career.adapter.persistence.profile

import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

interface ProfileJpaRepo : JpaRepository<ProfileEntity, Long> {
    fun findByOwnerId(ownerId: String): ProfileEntity?
}

/** The [ProfilePort] port, on postgres. */
@Repository
@Transactional
class ProfileJpaAdapter(
    private val repo: ProfileJpaRepo,
) : ProfilePort {
    @Transactional(readOnly = true)
    override fun findByOwner(ownerId: OwnerId): Profile? = repo.findByOwnerId(ownerId.value)?.toDomain()

    override fun save(profile: Profile): Profile {
        val entity = ProfileEntity.of(profile)
        profile.id?.let { id -> repo.findById(id).ifPresent { entity.createdAt = it.createdAt } }
        return repo.save(entity).toDomain()
    }
}
