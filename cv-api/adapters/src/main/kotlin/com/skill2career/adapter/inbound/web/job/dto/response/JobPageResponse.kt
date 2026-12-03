package com.skill2career.adapter.inbound.web.job.dto.response

import com.skill2career.domain.job.model.JobPage

/** One page of jobs, and how many there are on all the pages. */
data class JobPageResponse(
    val jobs: List<JobMatchResponse>,
    /** This page's number, from 1. */
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val totalPages: Int,
)
