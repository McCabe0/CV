package com.skill2career.application.job.model

import com.skill2career.domain.job.model.ListedJob

/** Some of the jobs a search found, and how many it found in all. */
data class FoundJobs(
    val jobs: List<ListedJob>,
    val total: Int,
)
