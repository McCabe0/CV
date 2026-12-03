package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.ListedJob

/** A job, active or not, with the name of the company that lists it, as the agents are shown it. */
fun interface ListedJobPort {
    fun find(id: Long): ListedJob?
}
