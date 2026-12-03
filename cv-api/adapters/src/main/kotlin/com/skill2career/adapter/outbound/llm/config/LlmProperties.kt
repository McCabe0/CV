package com.skill2career.adapter.outbound.llm.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Which LLM the agents use. `provider` and `model` are for all of them, unless an agent names its own, eg a
 * quicker model for the critic and the interviewer, so a CV is written sooner. See decisions/agents.md.
 */
@ConfigurationProperties("llm")
data class LlmProperties(
    val provider: Name = Name.GEMINI,
    /** The model, for every agent. Unset: the provider's default. */
    val model: String? = null,
    val gemini: Provider = Provider(),
    val claude: Provider = Provider(),
    val interviewer: Agent = Agent(),
    val writer: Agent = Agent(),
    val critic: Agent = Agent(),
) {
    enum class Name { GEMINI, CLAUDE }

    data class Provider(
        val apiKey: String? = null,
        /** Only to point at a stand in, eg wiremock in the tests. */
        val baseUrl: String? = null,
    )

    /** One agent's own provider and model. Unset or blank: the ones for all agents. */
    data class Agent(
        val provider: Name? = null,
        val model: String? = null,
    )
}
