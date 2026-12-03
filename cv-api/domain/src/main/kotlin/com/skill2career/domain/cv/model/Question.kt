package com.skill2career.domain.cv.model

/** Something the interviewer asks, because a strong CV needs it and the profile does not say it. */
data class Question(
    val id: Int,
    val text: String,
) {
    init {
        require(id > 0) { "a question needs an id to answer it by" }
        require(text.isNotBlank()) { "a question needs words" }
    }
}
