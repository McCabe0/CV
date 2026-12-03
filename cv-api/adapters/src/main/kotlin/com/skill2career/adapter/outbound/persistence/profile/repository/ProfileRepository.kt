package com.skill2career.adapter.outbound.persistence.profile.repository

import com.skill2career.adapter.outbound.persistence.profile.entity.ProfileEntity
import org.springframework.data.jpa.repository.JpaRepository

interface ProfileRepository : JpaRepository<ProfileEntity, Long> {
    fun findByOwnerId(ownerId: String): ProfileEntity?
}
