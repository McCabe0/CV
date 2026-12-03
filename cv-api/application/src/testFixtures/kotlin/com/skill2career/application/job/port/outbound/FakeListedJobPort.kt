package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.ListedJob

class FakeListedJobPort(
    private val jobs: JobPort = FakeJobPort(),
    private val companies: TrackedCompanyPort = FakeTrackedCompanyPort(),
) : ListedJobPort {
    override fun find(id: Long): ListedJob? {
        val job = jobs.find(id) ?: return null
        val company = companies.find(job.companyId) ?: return null
        return ListedJob(job, company.name)
    }
}
