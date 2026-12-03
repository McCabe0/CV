package com.skill2career.domain.cv.model

/** The critic's verdict on one draft. */
data class Review(
    val score: Int,
    val approvedByCritic: Boolean,
    val issues: List<Issue> = emptyList(),
) {
    init {
        require(score in 0..100) { "a score is out of 100" }
    }

    val approved: Boolean get() = approvedByCritic && issues.none { it.kind == IssueKind.INVENTED_FACT }
}
