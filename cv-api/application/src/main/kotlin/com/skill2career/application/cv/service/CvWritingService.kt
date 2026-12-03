package com.skill2career.application.cv.service

import com.skill2career.application.common.exception.AgentFailure
import com.skill2career.application.cv.exception.CvRequestNotFound
import com.skill2career.application.cv.model.Brief
import com.skill2career.application.cv.port.inbound.AdvanceCvRequestUseCase
import com.skill2career.application.cv.port.inbound.GiveUpOnCvRequestUseCase
import com.skill2career.application.cv.port.outbound.CriticPort
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.cv.port.outbound.InterviewerPort
import com.skill2career.application.cv.port.outbound.WriterPort
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Round

/**
 * What the cv-worker does, for each message. Each step is safe to run twice for the same request, as a
 * message can be delivered more than once: it does nothing, or carries on from where it got to.
 */
class CvWritingService(
    private val requests: CvRequestPort,
    private val profiles: ProfilePort,
    private val interviewer: InterviewerPort,
    private val writer: WriterPort,
    private val critic: CriticPort,
    private val jobs: ListedJobPort,
) : AdvanceCvRequestUseCase,
    GiveUpOnCvRequestUseCase {
    override fun advance(id: Long): CvRequest {
        val request = interview(id)
        return if (request.status == CvStatus.WRITING) write(id) else request
    }

    override fun giveUp(id: Long): CvRequest? {
        val request = requests.find(id) ?: return null
        if (request.status == CvStatus.COMPLETED || request.status == CvStatus.FAILED) return request
        return requests.save(request.failed(BUSY))
    }

    internal fun interview(id: Long): CvRequest {
        val request = requests.find(id) ?: throw CvRequestNotFound(id)
        if (request.status != CvStatus.REQUESTED) return request

        val profile = profiles.findByOwner(request.ownerId) ?: return requests.save(request.failed(PROFILE_GONE))
        return try {
            val questions = interviewer.questionsFor(profile).take(CvRequest.MAX_QUESTIONS)
            requests.save(request.asked(questions))
        } catch (failure: AgentFailure) {
            requests.save(request.failed("The interviewer failed: ${failure.message}"))
        }
    }

    /**
     * The writer and critic, in turn, until a draft is approved or the rounds run out. A CV for a job is
     * aimed at it even if the job stopped being listed meanwhile: the candidate asked for it.
     */
    internal fun write(id: Long): CvRequest {
        var request = requests.find(id) ?: throw CvRequestNotFound(id)
        if (request.status != CvStatus.WRITING) return request

        val profile = profiles.findByOwner(request.ownerId) ?: return requests.save(request.failed(PROFILE_GONE))
        val job = request.jobId?.let(jobs::find)
        try {
            while (request.needsAnotherRound) {
                val brief = Brief(profile, request.rounds.lastOrNull(), job)
                val draft = writer.write(brief)
                val review = critic.review(brief, draft)
                // Saved each round, so the candidate sees progress, and a restart carries on from here.
                request = requests.save(request.withRound(Round(request.rounds.size + 1, draft, review)))
            }
        } catch (failure: AgentFailure) {
            return requests.save(request.failed("The writer or critic failed: ${failure.message}"))
        }
        return requests.save(request.completed())
    }

    private companion object {
        const val PROFILE_GONE = "The profile was deleted"
        const val BUSY = "Our writing service is busy right now. Please try again in a few minutes."
    }
}
