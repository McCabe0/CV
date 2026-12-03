package com.skill2career.domain.job.model

/** A job that fits a candidate, and which of their skills it asks for, in their spelling. */
data class JobMatch(
    val job: Job,
    val company: String,
    val matchedSkills: List<String>,
)
