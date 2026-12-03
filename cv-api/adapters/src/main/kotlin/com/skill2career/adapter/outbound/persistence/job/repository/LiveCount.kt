package com.skill2career.adapter.outbound.persistence.job.repository

/** How many live jobs one company has. */
interface LiveCount {
    val companyId: Long
    val jobs: Long
}
