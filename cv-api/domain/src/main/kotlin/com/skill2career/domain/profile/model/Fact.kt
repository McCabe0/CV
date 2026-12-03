package com.skill2career.domain.profile.model

/** Something the candidate told the interviewer: as much a fact for their CVs as the rest of the profile. */
data class Fact(
    val question: String,
    val answer: String,
) {
    init {
        require(question.isNotBlank()) { "a fact needs its question" }
        require(answer.isNotBlank()) { "a fact needs an answer" }
    }
}
