package com.skill2career.adapter.outbound.llm

/** The LLM for each agent. Agents on the same provider and model share one client. */
data class AgentLlms(
    val interviewer: LlmClient,
    val writer: LlmClient,
    val critic: LlmClient,
    /** For everything else, eg the fit summary. */
    val default: LlmClient,
)
