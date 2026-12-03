package com.skill2career.domain.job.model

/** A job, with the name of the company that lists it. */
data class ListedJob(
    val job: Job,
    val company: String,
)
