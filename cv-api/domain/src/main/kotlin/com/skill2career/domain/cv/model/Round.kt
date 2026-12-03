package com.skill2career.domain.cv.model

/** One turn of the loop: the writer's draft and the critic's review of it. */
data class Round(
    val number: Int,
    val draft: Cv,
    val review: Review,
)
