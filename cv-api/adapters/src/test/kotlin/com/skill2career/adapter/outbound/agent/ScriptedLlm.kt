package com.skill2career.adapter.outbound.agent

import com.skill2career.adapter.outbound.llm.LlmClient
import com.skill2career.adapter.outbound.llm.LlmRequest

/** An LLM that gives these answers in turn, an exception being thrown, and keeps every request. */
class ScriptedLlm(
    vararg answers: Any,
) : LlmClient {
    private val next = answers.iterator()
    val requests = mutableListOf<LlmRequest>()

    override fun complete(request: LlmRequest): String {
        requests += request
        return when (val answer = next.next()) {
            is Throwable -> throw answer
            else -> answer.toString()
        }
    }
}
