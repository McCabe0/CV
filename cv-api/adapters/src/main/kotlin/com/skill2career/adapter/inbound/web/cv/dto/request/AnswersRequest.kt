package com.skill2career.adapter.inbound.web.cv.dto.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.Size

@Schema(description = "The candidate's answers. A question left out is skipped.")
data class AnswersRequest(
    @field:Size(max = 5)
    val answers: List<
        @Valid
        AnswerRequest,
    > = emptyList(),
)
