package com.skill2career.application.cv.port.outbound

import com.skill2career.application.cv.model.Brief
import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.Review

/** Scores a draft against the rubric, and says what to fix. */
fun interface CriticPort {
    fun review(
        brief: Brief,
        draft: Cv,
    ): Review
}
