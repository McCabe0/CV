package com.skill2career.application.job.service

import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.domain.job.model.ListedJob

/** A job, active or not, with the name of the company that lists it, as the agents are shown it. */
class ListedJobFinder(
    private val jobs: JobPort,
    private val companies: TrackedCompanyPort,
) {
    fun find(id: Long): ListedJob? {
        val job = jobs.find(id) ?: return null
        val company = companies.find(job.companyId) ?: return null
        return ListedJob(job, company.name)
    }
}
