package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

/** One applicant tracking system's public job board. Throws when the board cannot be read. */
interface JobBoardPort {
    val type: SourceType

    fun fetch(company: TrackedCompany): List<JobPosting>
}
