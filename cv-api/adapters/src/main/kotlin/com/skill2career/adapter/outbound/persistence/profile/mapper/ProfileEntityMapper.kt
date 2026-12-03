package com.skill2career.adapter.outbound.persistence.profile.mapper

import com.skill2career.adapter.outbound.persistence.profile.entity.ProfileEntity
import com.skill2career.domain.profile.model.Contact
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.Skills

/** Translates between the [ProfileEntity] table row and the domain's [Profile]: the domain never sees the row. */
object ProfileEntityMapper {
    fun toDomain(entity: ProfileEntity): Profile =
        Profile(
            id = entity.id,
            ownerId = OwnerId(entity.ownerId),
            name = entity.name,
            skills = Skills(entity.skills),
            experience = entity.experience,
            education = entity.education,
            targetRole = entity.targetRole,
            yearsOfExperience = entity.yearsOfExperience,
            location = entity.location,
            workAuthorization = entity.workAuthorization,
            projects = entity.projects,
            certifications = entity.certifications,
            languages = entity.languages,
            contact = Contact(email = entity.email, phone = entity.phone, linkedin = entity.linkedin, portfolio = entity.portfolio),
            workHistory = entity.workHistory,
            educationHistory = entity.educationHistory,
            facts = entity.facts,
        )

    fun toEntity(profile: Profile): ProfileEntity =
        ProfileEntity(
            id = profile.id,
            ownerId = profile.ownerId.value,
            name = profile.name,
            skills = profile.skills.toList(),
            experience = profile.experience,
            education = profile.education,
            targetRole = profile.targetRole,
            yearsOfExperience = profile.yearsOfExperience,
            location = profile.location,
            workAuthorization = profile.workAuthorization,
            projects = profile.projects,
            certifications = profile.certifications,
            languages = profile.languages,
            email = profile.contact.email,
            phone = profile.contact.phone,
            linkedin = profile.contact.linkedin,
            portfolio = profile.contact.portfolio,
            workHistory = profile.workHistory,
            educationHistory = profile.educationHistory,
            facts = profile.facts,
        )
}
