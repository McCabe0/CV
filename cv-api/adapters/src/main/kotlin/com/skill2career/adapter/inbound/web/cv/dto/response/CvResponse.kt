package com.skill2career.adapter.inbound.web.cv.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(name = "Cv")
data class CvResponse(
    val summary: String,
    val skills: List<String>,
    val roles: List<CvRoleResponse>,
    val education: List<String>,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>,
)
