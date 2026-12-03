package com.skill2career.adapter.inbound.web.profile.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(name = "Education")
data class EducationResponse(
    val qualification: String,
    val institution: String,
    val startDate: String?,
    val endDate: String?,
    val grade: String?,
    val details: String?,
)
