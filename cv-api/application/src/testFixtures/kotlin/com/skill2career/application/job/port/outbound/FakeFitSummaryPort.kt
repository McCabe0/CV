package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.profile.model.OwnerId

// Hand written fakes of the summary ports, for any module's tests.

class FakeFitSummaryPort : FitSummaryPort {
    private val summaries = mutableMapOf<Long, FitSummary>()
    private var nextId = 1L

    /** The ids of the summaries queued for the cv-worker, in order. */
    val queued = mutableListOf<Long>()

    override fun save(
        summary: FitSummary,
        queueWork: Boolean,
    ): FitSummary {
        val saved = if (summary.id == null) summary.copy(id = nextId++) else summary
        summaries[saved.id!!] = saved
        if (queueWork) queued += saved.id!!
        return saved
    }

    override fun find(id: Long): FitSummary? = summaries[id]

    override fun find(
        ownerId: OwnerId,
        jobId: Long,
    ): FitSummary? = summaries.values.firstOrNull { it.ownerId == ownerId && it.jobId == jobId }
}
