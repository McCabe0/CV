package com.skill2career.domain.cv.model

/** A role on the CV, as the writer phrased it. */
data class CvRole(
    val title: String,
    val company: String,
    val dates: String? = null,
    val bullets: List<String> = emptyList(),
)
