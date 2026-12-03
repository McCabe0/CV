package com.skill2career.application.common.exception

/**
 * An agent gave no usable answer, even after its retry. The request fails, as asking again will not
 * help. Any other error, eg the LLM being down, is let through so the message is retried later.
 */
class AgentFailure(
    message: String,
) : RuntimeException(message)
