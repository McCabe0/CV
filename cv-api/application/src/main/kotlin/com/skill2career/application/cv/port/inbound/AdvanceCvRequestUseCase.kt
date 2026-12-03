package com.skill2career.application.cv.port.inbound

import com.skill2career.domain.cv.model.CvRequest

/**
 * Takes a request as far as it can go without the candidate: the interview, then, if nothing needs
 * asking or it has been answered, the writing. What the cv-worker does for each queued request.
 */
interface AdvanceCvRequestUseCase {
    fun advance(id: Long): CvRequest
}
