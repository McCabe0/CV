package com.skill2career.adapter.outbound.llm

/**
 * One call to an LLM, for json that fits a schema. The schema is plain json schema, as maps and lists,
 * the same for every provider.
 */
data class LlmRequest(
    val system: String,
    val prompt: String,
    val schema: Map<String, Any>,
)
