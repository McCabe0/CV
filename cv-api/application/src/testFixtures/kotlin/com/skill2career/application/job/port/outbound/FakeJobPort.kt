package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.Job

class FakeJobPort : JobPort {
    private val jobs = mutableMapOf<Long, Job>()
    private var nextId = 1L

    /** What the last [saveAll] was given. */
    var lastSaved: List<Job> = emptyList()
        private set

    override fun forCompany(companyId: Long): List<Job> = jobs.values.filter { it.companyId == companyId }.sortedBy { it.id }

    override fun find(id: Long): Job? = jobs[id]

    override fun saveAll(jobs: List<Job>) {
        lastSaved = jobs
        jobs.forEach { job ->
            val saved = if (job.id == null) job.copy(id = nextId++) else job
            this.jobs[saved.id!!] = saved
        }
    }

    override fun liveCounts(): Map<Long, Int> =
        jobs.values
            .filter { it.active }
            .groupingBy { it.companyId }
            .eachCount()
}
