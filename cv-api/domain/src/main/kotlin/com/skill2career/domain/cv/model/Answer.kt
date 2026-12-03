package com.skill2career.domain.cv.model

/** The candidate's answer, a fact they gave. No words is a skip, which is always allowed. */
data class Answer(
    val questionId: Int,
    val text: String?,
) {
    val skipped: Boolean get() = text.isNullOrBlank()
}
