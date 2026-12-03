package com.skill2career.adapter.outbound.llm

import com.skill2career.adapter.outbound.llm.config.ClaudeSettings
import com.skill2career.adapter.outbound.llm.config.GeminiSettings
import com.skill2career.adapter.outbound.llm.config.LlmProperties

object LlmClientFactory {
    /** The LLM for all agents, from `llm.provider` and `llm.model`. */
    fun create(properties: LlmProperties): LlmClient = create(properties, LlmProperties.Agent())

    /** The LLM for one agent: its own provider and model where it names them, else the ones for all. */
    fun create(
        properties: LlmProperties,
        agent: LlmProperties.Agent,
    ): LlmClient =
        when (val settings = settingsFor(properties, agent)) {
            is GeminiSettings -> GeminiClient(settings)
            is ClaudeSettings -> ClaudeClient(settings)
            else -> error("no client for $settings")
        }

    /** A client per agent, shared where agents ask for the same provider and model. */
    fun forAgents(properties: LlmProperties): AgentLlms {
        val clients = mutableMapOf<Any, LlmClient>()

        fun clientFor(agent: LlmProperties.Agent): LlmClient =
            clients.getOrPut(settingsFor(properties, agent)) { create(properties, agent) }

        return AgentLlms(
            interviewer = clientFor(properties.interviewer),
            writer = clientFor(properties.writer),
            critic = clientFor(properties.critic),
            default = clientFor(LlmProperties.Agent()),
        )
    }

    fun geminiSettings(
        properties: LlmProperties,
        agent: LlmProperties.Agent = LlmProperties.Agent(),
    ): GeminiSettings {
        val defaults = GeminiSettings(apiKey = key(properties.gemini, "gemini", "GEMINI_API_KEY"))
        return defaults.copy(
            model = modelOf(properties, agent) ?: defaults.model,
            baseUrl = properties.gemini.baseUrl ?: defaults.baseUrl,
        )
    }

    fun claudeSettings(
        properties: LlmProperties,
        agent: LlmProperties.Agent = LlmProperties.Agent(),
    ): ClaudeSettings {
        val defaults = ClaudeSettings(apiKey = key(properties.claude, "claude", "ANTHROPIC_API_KEY"))
        return defaults.copy(
            model = modelOf(properties, agent) ?: defaults.model,
            baseUrl = properties.claude.baseUrl ?: defaults.baseUrl,
        )
    }

    private fun settingsFor(
        properties: LlmProperties,
        agent: LlmProperties.Agent,
    ): Any =
        when (agent.provider ?: properties.provider) {
            LlmProperties.Name.GEMINI -> geminiSettings(properties, agent)
            LlmProperties.Name.CLAUDE -> claudeSettings(properties, agent)
        }

    /**
     * The agent's own model, else the one for all agents. An agent on another provider than the one for all
     * never takes that one's model, which its provider would not know: it gets its provider's default.
     */
    private fun modelOf(
        properties: LlmProperties,
        agent: LlmProperties.Agent,
    ): String? {
        agent.model?.ifBlank { null }?.let { return it }
        val otherProvider = agent.provider != null && agent.provider != properties.provider
        return if (otherProvider) null else properties.model?.ifBlank { null }
    }

    /** The cv-worker fails at its start without a key, rather than at its first CV. */
    private fun key(
        provider: LlmProperties.Provider,
        name: String,
        variable: String,
    ): String {
        val key = provider.apiKey
        check(!key.isNullOrBlank()) { "an agent uses $name, so set $variable (llm.$name.api-key)" }
        return key
    }
}
