package com.skill2career.adapter.outbound.llm.exception

/** The provider could not be used just now: rate limited, failing or unreachable. The message is retried later. */
class LlmUnavailable(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
