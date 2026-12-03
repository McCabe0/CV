package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.profile.model.OwnerId

/** The jobs that fit a candidate's skills, best first, a page at a time. */
interface MatchJobsUseCase {
    fun match(
        owner: OwnerId,
        filter: JobFilter,
        page: Int = 1,
    ): JobPage
}
