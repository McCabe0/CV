package com.skill2career.adapter.outbound.llm.config

import java.time.Duration

data class GeminiSettings(
    val apiKey: String,
    val model: String = "gemini-flash-latest",
    val baseUrl: String = "https://generativelanguage.googleapis.com/v1beta",
    val timeout: Duration = Duration.ofMinutes(5),
)
