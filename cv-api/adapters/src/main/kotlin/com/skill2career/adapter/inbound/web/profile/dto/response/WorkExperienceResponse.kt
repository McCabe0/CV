package com.skill2career.adapter.inbound.web.profile.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(name = "WorkExperience")
data class WorkExperienceResponse(
    val company: String,
    val title: String,
    val startDate: String?,
    val endDate: String?,
    val bullets: List<String>,
    val location: String?,
)
