package com.skill2career.adapter.inbound.web.job.dto.response

import com.skill2career.domain.job.model.FitSummary

data class FitSummaryResponse(
    val jobId: Long,
    /** WRITING, READY or FAILED. */
    val status: String,
    /** Why the job fits, once READY. */
    val text: String?,
    /** Why it could not be written, once FAILED. Asking again writes it afresh. */
    val failure: String?,
)
