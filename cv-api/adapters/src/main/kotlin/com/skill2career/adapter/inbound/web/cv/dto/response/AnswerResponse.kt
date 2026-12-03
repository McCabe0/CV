package com.skill2career.adapter.inbound.web.cv.dto.response

import io.swagger.v3.oas.annotations.media.Schema

data class AnswerResponse(
    val questionId: Int,
    @field:Schema(description = "Empty when skipped.")
    val text: String?,
)
