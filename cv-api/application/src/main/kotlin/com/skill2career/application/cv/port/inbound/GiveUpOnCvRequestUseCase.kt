package com.skill2career.application.cv.port.inbound

import com.skill2career.domain.cv.model.CvRequest

/**
 * The work could not be done, after every retry, eg the LLM was overloaded throughout. Rather than leave
 * the candidate waiting on a request that will never move, it fails, with a reason they can act on: they
 * ask again later. The rounds already written are kept. See decisions/messaging.md.
 */
interface GiveUpOnCvRequestUseCase {
    fun giveUp(id: Long): CvRequest?
}
