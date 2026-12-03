package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.Job

/** Our copy of every board's jobs. */
interface JobPort {
    fun forCompany(companyId: Long): List<Job>

    /** The job, active or not; null when we never had it. */
    fun find(id: Long): Job?

    /** Saves new and changed jobs together: all of them, or none. */
    fun saveAll(jobs: List<Job>)

    /** How many active jobs each company has, by company id. A company with none is left out. */
    fun liveCounts(): Map<Long, Int>
}
