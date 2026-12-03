package com.skill2career.adapter.outbound.jobboard.exception

/** The board could not be read now: retry the crawl later. */
class JobBoardUnavailable(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
