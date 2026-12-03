package com.skill2career.adapter.inbound.web.cv.mapper

import com.skill2career.adapter.inbound.web.cv.dto.request.AnswersRequest
import com.skill2career.adapter.inbound.web.cv.dto.response.AnswerResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.CvJobResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.CvRequestResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.CvStatusDto
import com.skill2career.adapter.inbound.web.cv.dto.response.CvSummaryResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.IssueKindDto
import com.skill2career.adapter.inbound.web.cv.dto.response.IssueResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.QuestionResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.RoundResponse
import com.skill2career.application.cv.model.CvListing
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Issue
import com.skill2career.domain.cv.model.IssueKind
import com.skill2career.domain.cv.model.Round

/** Translates between a CV request and what the api takes and gives: the domain never reaches the wire. */
object CvRequestMapper {
    fun toResponse(request: CvRequest) =
        CvRequestResponse(
            jobId = request.jobId,
            id = request.id!!,
            status = toDto(request.status),
            questions = request.questions.map { QuestionResponse(it.id, it.text) },
            answers = request.answers.map { AnswerResponse(it.questionId, it.text) },
            rounds = request.rounds.map(::toResponse),
            cv = request.cv?.let(CvMapper::toResponse),
            failure = request.failure,
        )

    fun toResponse(listing: CvListing) =
        CvSummaryResponse(
            id = listing.summary.id,
            status = toDto(listing.summary.status),
            createdAt = listing.summary.createdAt,
            job = listing.job?.let { CvJobResponse(it.job.id!!, it.job.posting.title, it.company) },
        )

    fun toDomain(body: AnswersRequest): List<Answer> = body.answers.map { Answer(it.questionId, it.text) }

    fun toDto(status: CvStatus) = CvStatusDto.valueOf(status.name)

    private fun toResponse(round: Round) =
        RoundResponse(round.number, round.review.score, round.review.approved, round.review.issues.map(::toResponse), round.draft.summary)

    fun toDto(kind: IssueKind) = IssueKindDto.valueOf(kind.name)

    private fun toResponse(issue: Issue) = IssueResponse(toDto(issue.kind), issue.detail)
}
