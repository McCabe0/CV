package com.skill2career.domain.profile.model

/** A role the candidate has held. Dates are as given, eg `2021-03`; no end date while it is current. */
data class WorkExperience(
    val company: String,
    val title: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val bullets: List<String> = emptyList(),
    val location: String? = null,
)
