package com.skill2career.application.cv

import com.skill2career.application.job.JobNotFound
import com.skill2career.application.job.JobStore
import com.skill2career.application.job.ListedJobs
import com.skill2career.application.profile.ProfileNotFound
import com.skill2career.application.profile.ProfileStore
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.OwnerId

class RequestCv(
    private val profiles: ProfileStore,
    private val requests: CvRequestStore,
    private val jobs: JobStore,
) {
    fun request(
        ownerId: OwnerId,
        jobId: Long? = null,
    ): CvRequest {
        profiles.findByOwner(ownerId) ?: throw ProfileNotFound(ownerId)
        if (jobId != null) jobs.find(jobId)?.takeIf(Job::active) ?: throw JobNotFound(jobId)
        return requests.save(CvRequest.requested(ownerId, jobId), queueWork = true)
    }
}

class FindCvRequest(
    private val requests: CvRequestStore,
) {
    fun find(
        ownerId: OwnerId,
        id: Long,
    ): CvRequest = requests.findOwned(ownerId, id)
}

class DeleteCvRequest(
    private val requests: CvRequestStore,
) {
    fun delete(
        ownerId: OwnerId,
        id: Long,
    ) {
        val request = requests.findOwned(ownerId, id)
        check(request.finished) { throw CvRequestNotFinished(id) }
        requests.delete(id)
    }
}

data class CvListing(
    val summary: CvRequestSummary,
    val job: ListedJob?,
)

class ListCvRequests(
    private val requests: CvRequestStore,
    private val jobs: ListedJobs,
) {
    fun list(ownerId: OwnerId): List<CvListing> = requests.summariesFor(ownerId, LIMIT).map { CvListing(it, it.jobId?.let(jobs::find)) }

    companion object {
        const val LIMIT = 50
    }
}

class AnswerQuestions(
    private val requests: CvRequestStore,
    private val profiles: ProfileStore,
) {
    fun answer(
        ownerId: OwnerId,
        id: Long,
        answers: List<Answer>,
    ): CvRequest {
        val answered = requests.findOwned(ownerId, id).answered(answers)
        profiles.findByOwner(ownerId)?.let { profiles.save(it.withFacts(answered.facts())) }
        return requests.save(answered, queueWork = true)
    }
}
