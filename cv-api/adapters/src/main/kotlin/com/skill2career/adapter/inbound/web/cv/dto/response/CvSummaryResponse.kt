package com.skill2career.adapter.inbound.web.cv.dto.response

import com.skill2career.domain.cv.model.CvStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "One of your CV requests, in a list. The CV itself is read from the request.")
data class CvSummaryResponse(
    val id: Long,
    val status: CvStatusDto,
    val createdAt: Instant,
    @field:Schema(description = "The job it is aimed at; none for a general CV, or a job we no longer have.")
    val job: CvJobResponse?,
)
