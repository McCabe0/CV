package com.skill2career.adapter.inbound.web.cv.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size

data class AnswerRequest(
    @field:Min(1)
    val questionId: Int,
    // Long enough for a detailed answer. The ui counts down to it.
    @field:Size(max = 2000)
    @field:Schema(description = "Leave out, or empty, to skip the question.")
    val text: String? = null,
)
