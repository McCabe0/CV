package com.skill2career.adapter.inbound.web.cv.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(name = "CvRole")
data class CvRoleResponse(
    val title: String,
    val company: String,
    val dates: String?,
    val bullets: List<String>,
)
