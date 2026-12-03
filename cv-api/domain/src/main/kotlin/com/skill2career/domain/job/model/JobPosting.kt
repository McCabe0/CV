package com.skill2career.domain.job.model

/**
 * A job as its board lists it. The apply link is the company's own page. [workplace] is null when
 * the board does not say.
 */
data class JobPosting(
    val externalId: String,
    val title: String,
    val location: String?,
    val description: String,
    val applyUrl: String,
    val workplace: Workplace? = null,
) {
    init {
        require(externalId.isNotBlank()) { "a posting needs the board's id" }
        require(title.isNotBlank()) { "a posting needs a title" }
        require(applyUrl.isNotBlank()) { "a posting needs a link to apply" }
    }
}
