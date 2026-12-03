package com.skill2career.application.job.service

import com.skill2career.application.common.exception.AgentFailure
import com.skill2career.application.job.exception.FitSummaryNotFound
import com.skill2career.application.job.port.inbound.GiveUpOnFitSummaryUseCase
import com.skill2career.application.job.port.inbound.WriteFitSummaryUseCase
import com.skill2career.application.job.port.outbound.FitExplainerPort
import com.skill2career.application.job.port.outbound.FitSummaryPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.job.model.FitStatus
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.ListedJob

/** What the cv-worker does with the queued fit summaries: writes them, or gives up on them. */
class FitSummaryWritingService(
    private val summaries: FitSummaryPort,
    private val profiles: ProfilePort,
    private val jobs: JobPort,
    private val companies: TrackedCompanyPort,
    private val explainer: FitExplainerPort,
) : WriteFitSummaryUseCase,
    GiveUpOnFitSummaryUseCase {
    override fun write(id: Long): FitSummary {
        val summary = summaries.find(id) ?: throw FitSummaryNotFound("$id")
        if (summary.status != FitStatus.WRITING) return summary

        val profile = profiles.findByOwner(summary.ownerId) ?: return summaries.save(summary.failed(PROFILE_GONE))
        val job = jobs.find(summary.jobId)?.takeIf(Job::active) ?: return summaries.save(summary.failed(JOB_GONE))
        val company = companies.find(job.companyId) ?: return summaries.save(summary.failed(JOB_GONE))

        return try {
            summaries.save(summary.written(explainer.explain(profile, ListedJob(job, company.name))))
        } catch (failure: AgentFailure) {
            summaries.save(summary.failed("The summary could not be written: ${failure.message}"))
        }
    }

    override fun giveUp(id: Long): FitSummary? {
        val summary = summaries.find(id) ?: return null
        if (summary.status != FitStatus.WRITING) return summary
        return summaries.save(summary.failed(BUSY))
    }

    private companion object {
        const val PROFILE_GONE = "Your profile was deleted before this could be written."
        const val JOB_GONE = "The job is no longer listed."
        const val BUSY = "The AI was too busy to write this. Please ask again later."
    }
}
