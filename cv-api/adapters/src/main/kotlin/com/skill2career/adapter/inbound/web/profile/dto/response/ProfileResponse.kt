package com.skill2career.adapter.inbound.web.profile.dto.response

import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.WorkExperience

data class ProfileResponse(
    val id: Long,
    val name: String,
    val skills: List<String>,
    val experience: String?,
    val education: String?,
    val targetRole: String?,
    val yearsOfExperience: String?,
    val location: String?,
    val workAuthorization: String?,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>,
    val email: String?,
    val phone: String?,
    val linkedin: String?,
    val portfolio: String?,
    val workHistory: List<WorkExperienceResponse>,
    val educationHistory: List<EducationResponse>,
)
