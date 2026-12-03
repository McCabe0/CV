package com.skill2career.adapter.inbound.web.cv.dto.request

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "What to aim the CV at. No body, or no jobId, for a general CV.")
data class CvRequestBody(
    @field:Schema(description = "A listed job, from your matches.")
    val jobId: Long? = null,
)
