package com.skill2career.domain.cv.model

/** What the critic checks for. See decisions/agents.md. */
enum class IssueKind {
    /** A claim that is in neither the profile nor the answers. */
    INVENTED_FACT,

    /** A bullet that says what was done, not what came of it. */
    NO_IMPACT,

    /** A keyword of the target role that applicant tracking systems will look for. */
    MISSING_KEYWORD,

    /** A summary that could be about anyone. */
    GENERIC_SUMMARY,
    OTHER,
}
