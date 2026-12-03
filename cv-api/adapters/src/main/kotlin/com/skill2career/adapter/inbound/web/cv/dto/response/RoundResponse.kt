package com.skill2career.adapter.inbound.web.cv.dto.response

import com.skill2career.domain.cv.model.Issue
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "One turn of the writer and the critic: the critic's review, and the draft's summary.")
data class RoundResponse(
    val number: Int,
    val score: Int,
    val approved: Boolean,
    val issues: List<IssueResponse>,
    val summary: String,
)
