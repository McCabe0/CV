package com.skill2career.application.job.service

import com.skill2career.application.job.exception.FitSummaryNotFound
import com.skill2career.application.job.exception.JobNotFound
import com.skill2career.application.job.port.inbound.FindFitSummaryUseCase
import com.skill2career.application.job.port.inbound.RequestFitSummaryUseCase
import com.skill2career.application.job.port.outbound.FitSummaryPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.job.model.FitStatus
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.profile.model.OwnerId

/** Why a job fits a candidate, as they ask for it in the jobs zone. */
class FitSummaryService(
    private val profiles: ProfilePort,
    private val jobs: JobPort,
    private val summaries: FitSummaryPort,
) : RequestFitSummaryUseCase,
    FindFitSummaryUseCase {
    override fun request(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary {
        profiles.findByOwner(ownerId) ?: throw ProfileNotFound(ownerId)
        jobs.find(jobId)?.takeIf(Job::active) ?: throw JobNotFound(jobId)

        val existing = summaries.find(ownerId, jobId)
        return when {
            existing == null -> summaries.save(FitSummary(ownerId = ownerId, jobId = jobId), queueWork = true)
            existing.status == FitStatus.FAILED -> summaries.save(existing.askedAgain(), queueWork = true)
            else -> existing
        }
    }

    override fun find(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary = summaries.find(ownerId, jobId) ?: throw FitSummaryNotFound("of job $jobId")
}
