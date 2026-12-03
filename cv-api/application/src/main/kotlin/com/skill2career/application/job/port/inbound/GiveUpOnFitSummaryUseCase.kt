package com.skill2career.application.job.port.inbound

import com.skill2career.domain.job.model.FitSummary

/**
 * The summary could not be written after every retry, eg the LLM was busy throughout. It fails, so the
 * candidate is not left waiting, and can ask again later. One already written is left as it is.
 */
interface GiveUpOnFitSummaryUseCase {
    fun giveUp(id: Long): FitSummary?
}
