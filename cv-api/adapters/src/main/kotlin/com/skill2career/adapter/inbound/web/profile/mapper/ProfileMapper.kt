package com.skill2career.adapter.inbound.web.profile.mapper

import com.skill2career.adapter.inbound.web.profile.dto.request.ProfileRequest
import com.skill2career.adapter.inbound.web.profile.dto.response.EducationResponse
import com.skill2career.adapter.inbound.web.profile.dto.response.ProfileResponse
import com.skill2career.adapter.inbound.web.profile.dto.response.WorkExperienceResponse
import com.skill2career.domain.profile.model.Contact
import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.Skills
import com.skill2career.domain.profile.model.WorkExperience

/** Translates between the profile and what the api takes and gives. Blank optional text is taken as not given. */
object ProfileMapper {
    fun toDomain(
        request: ProfileRequest,
        ownerId: OwnerId,
    ): Profile =
        Profile(
            ownerId = ownerId,
            name = request.name.trim(),
            skills = Skills(request.skills),
            experience = request.experience?.ifBlank { null },
            education = request.education?.ifBlank { null },
            targetRole = request.targetRole,
            yearsOfExperience = request.yearsOfExperience,
            location = request.location,
            workAuthorization = request.workAuthorization,
            projects = request.projects,
            certifications = request.certifications,
            languages = request.languages,
            contact = Contact(email = request.email, phone = request.phone, linkedin = request.linkedin, portfolio = request.portfolio),
            workHistory =
                request.workHistory.map {
                    WorkExperience(
                        company = it.company,
                        title = it.title,
                        startDate = it.startDate?.ifBlank { null },
                        endDate = it.endDate?.ifBlank { null },
                        bullets = it.bullets,
                        location = it.location?.ifBlank { null },
                    )
                },
            educationHistory =
                request.educationHistory.map {
                    Education(
                        qualification = it.qualification,
                        institution = it.institution,
                        startDate = it.startDate?.ifBlank { null },
                        endDate = it.endDate?.ifBlank { null },
                        grade = it.grade?.ifBlank { null },
                        details = it.details?.ifBlank { null },
                    )
                },
        )

    fun toResponse(profile: Profile): ProfileResponse =
        ProfileResponse(
            id = profile.id!!,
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
            workHistory =
                profile.workHistory.map {
                    WorkExperienceResponse(
                        it.company,
                        it.title,
                        it.startDate,
                        it.endDate,
                        it.bullets,
                        it.location,
                    )
                },
            educationHistory =
                profile.educationHistory.map {
                    EducationResponse(it.qualification, it.institution, it.startDate, it.endDate, it.grade, it.details)
                },
        )
}
