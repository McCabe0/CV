package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

class FakeJobBoardPort(
    override val type: SourceType,
) : JobBoardPort {
    private val boards = mutableMapOf<String, List<JobPosting>>()
    private var failing = false
    val fetched = mutableListOf<TrackedCompany>()

    fun lists(
        company: TrackedCompany,
        vararg postings: JobPosting,
    ) {
        boards[company.boardToken] = postings.toList()
    }

    fun fails() {
        failing = true
    }

    override fun fetch(company: TrackedCompany): List<JobPosting> {
        fetched += company
        check(!failing) { "the board is down" }
        return boards[company.boardToken].orEmpty()
    }
}
