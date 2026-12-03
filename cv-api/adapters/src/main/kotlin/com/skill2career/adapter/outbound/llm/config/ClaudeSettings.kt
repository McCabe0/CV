package com.skill2career.adapter.outbound.llm.config

import java.time.Duration

data class ClaudeSettings(
    val apiKey: String,
    val model: String = "claude-opus-5-5",
    val baseUrl: String = "https://api.anthropic.com",
    /** The sdk's own retries of a rate limit or a failure, before the message is retried. */
    val maxRetries: Int = 2,
    val timeout: Duration = Duration.ofMinutes(5),
)
