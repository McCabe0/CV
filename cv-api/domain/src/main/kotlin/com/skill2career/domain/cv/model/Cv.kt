package com.skill2career.domain.cv.model

/** The CV itself: structured, so it can be shown, checked and turned into a pdf the same way. */
data class Cv(
    val summary: String,
    val skills: List<String>,
    val roles: List<CvRole> = emptyList(),
    val education: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
) {
    init {
        require(summary.isNotBlank()) { "a CV needs a summary" }
        require(skills.isNotEmpty()) { "a CV needs at least one skill" }
    }
}
