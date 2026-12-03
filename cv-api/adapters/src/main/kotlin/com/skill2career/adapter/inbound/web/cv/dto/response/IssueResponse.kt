package com.skill2career.adapter.inbound.web.cv.dto.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(name = "Issue")
data class IssueResponse(
    val kind: IssueKindDto,
    val detail: String,
)
