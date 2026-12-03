package com.skill2career.adapter.outbound.llm.exception

/** The model answered, but not with something usable: it refused, or stopped short. Retrying the message will not help. */
class LlmUnusableAnswer(
    message: String,
) : RuntimeException(message)
