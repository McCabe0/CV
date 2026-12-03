package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.profile.model.OwnerId

/** Every live job that matches what a candidate typed, whatever their skills, a page at a time. */
interface SearchJobsUseCase {
    fun search(
        owner: OwnerId,
        text: String,
        filter: JobFilter,
        page: Int = 1,
    ): JobPage
}
