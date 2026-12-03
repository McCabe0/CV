package com.skill2career.adapter.inbound.web.cv.dto.response

import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "A CV request: the interviewer's questions, each round, and the finished CV once completed.")
data class CvRequestResponse(
    val id: Long,
    val status: CvStatusDto,
    val questions: List<QuestionResponse>,
    val answers: List<AnswerResponse>,
    val rounds: List<RoundResponse>,
    @field:Schema(description = "Only once completed.")
    val cv: CvResponse?,
    @field:Schema(description = "Only once failed: why.")
    val failure: String?,
    @field:Schema(description = "The job this CV is aimed at; none for a general CV.")
    val jobId: Long? = null,
)
