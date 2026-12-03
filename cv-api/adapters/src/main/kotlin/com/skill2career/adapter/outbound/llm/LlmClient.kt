package com.skill2career.adapter.outbound.llm

/** An LLM provider. Under the agents only: the application never sees it. See decisions/agents.md. */
fun interface LlmClient {
    /** The model's answer: json text, meant to fit the request's schema. */
    fun complete(request: LlmRequest): String
}
