package com.skill2career.domain.profile.model

/** A qualification, and where and when it was studied for. */
data class Education(
    val qualification: String,
    val institution: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val grade: String? = null,
    /** Modules, a thesis, awards: anything else worth saying. */
    val details: String? = null,
) {
    init {
        require(qualification.isNotBlank()) { "education needs its qualification" }
        require(institution.isNotBlank()) { "education needs where it was studied" }
    }
}
