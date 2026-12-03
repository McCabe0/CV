package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.FitSummary

/**
 * What the cv-worker does for each queued summary. Safe to run twice, as a message can come twice: a
 * summary no longer being written is left as it is. An agent failure fails it, as asking the LLM again
 * will not help; any other error is let through, so the message is retried.
 */
interface WriteFitSummaryUseCase {
    fun write(id: Long): FitSummary
}
