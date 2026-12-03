package com.skill2career.application.cv.service

import com.skill2career.application.cv.exception.CvRequestNotFinished
import com.skill2career.application.cv.exception.CvRequestNotFound
import com.skill2career.application.cv.model.CvListing
import com.skill2career.application.cv.port.inbound.AnswerQuestionsUseCase
import com.skill2career.application.cv.port.inbound.DeleteCvRequestUseCase
import com.skill2career.application.cv.port.inbound.FindCvRequestUseCase
import com.skill2career.application.cv.port.inbound.ListCvRequestsUseCase
import com.skill2career.application.cv.port.inbound.RequestCvUseCase
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.job.exception.JobNotFound
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.profile.model.OwnerId

/** What a candidate does with their CV requests, in the CV zone. */
class CvRequestService(
    private val requests: CvRequestPort,
    private val profiles: ProfilePort,
    private val jobs: JobPort,
    private val listedJobs: ListedJobPort,
) : RequestCvUseCase,
    FindCvRequestUseCase,
    ListCvRequestsUseCase,
    AnswerQuestionsUseCase,
    DeleteCvRequestUseCase {
    override fun request(
        ownerId: OwnerId,
        jobId: Long?,
    ): CvRequest {
        profiles.findByOwner(ownerId) ?: throw ProfileNotFound(ownerId)
        if (jobId != null) jobs.find(jobId)?.takeIf(Job::active) ?: throw JobNotFound(jobId)
        return requests.save(CvRequest.requested(ownerId, jobId), queueWork = true)
    }

    override fun find(
        ownerId: OwnerId,
        id: Long,
    ): CvRequest = findOwned(ownerId, id)

    override fun list(ownerId: OwnerId): List<CvListing> =
        requests
            .summariesFor(ownerId, ListCvRequestsUseCase.LIMIT)
            .map { CvListing(it, it.jobId?.let(listedJobs::find)) }

    override fun answer(
        ownerId: OwnerId,
        id: Long,
        answers: List<Answer>,
    ): CvRequest {
        val answered = findOwned(ownerId, id).answered(answers)
        profiles.findByOwner(ownerId)?.let { profiles.save(it.withFacts(answered.facts())) }
        return requests.save(answered, queueWork = true)
    }

    override fun delete(
        ownerId: OwnerId,
        id: Long,
    ) {
        val request = findOwned(ownerId, id)
        check(request.finished) { throw CvRequestNotFinished(id) }
        requests.delete(id)
    }

    private fun findOwned(
        ownerId: OwnerId,
        id: Long,
    ): CvRequest = requests.find(id)?.takeIf { it.ownerId == ownerId } ?: throw CvRequestNotFound(id)
}
