package com.skill2career.adapter.outbound.llm

import com.skill2career.adapter.outbound.llm.config.ClaudeSettings
import com.skill2career.adapter.outbound.llm.config.GeminiSettings
import com.skill2career.adapter.outbound.llm.config.LlmProperties
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class LlmClientFactoryTest {
    @Test
    fun `uses gemini by default`() {
        assertThat(LlmClientFactory.create(LlmProperties(gemini = LlmProperties.Provider(apiKey = "key"))))
            .isInstanceOf(GeminiClient::class.java)
    }

    @Test
    fun `uses claude when asked`() {
        val properties = LlmProperties(provider = LlmProperties.Name.CLAUDE, claude = LlmProperties.Provider(apiKey = "key"))

        assertThat(LlmClientFactory.create(properties)).isInstanceOf(ClaudeClient::class.java)
    }

    @Test
    fun `fails at the start without a key for the provider chosen, naming the setting`() {
        assertThatThrownBy { LlmClientFactory.create(LlmProperties()) }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("GEMINI_API_KEY")
        assertThatThrownBy { LlmClientFactory.create(LlmProperties(provider = LlmProperties.Name.CLAUDE)) }
            .hasMessageContaining("ANTHROPIC_API_KEY")
    }

    @Test
    fun `the model and address can be set, eg for tests`() {
        val properties =
            LlmProperties(
                model = "gemini-other",
                gemini = LlmProperties.Provider(apiKey = "key", baseUrl = "http://localhost:9/v1beta"),
            )

        assertThat(LlmClientFactory.geminiSettings(properties))
            .isEqualTo(GeminiSettings(apiKey = "key", model = "gemini-other", baseUrl = "http://localhost:9/v1beta"))
    }

    @Test
    fun `a blank model, as an unset environment variable gives, is the provider's default`() {
        val properties = LlmProperties(model = "", claude = LlmProperties.Provider(apiKey = "key"))

        assertThat(LlmClientFactory.claudeSettings(properties).model).isEqualTo("claude-opus-5-5")
    }

    @Test
    fun `without a model or address, each provider's own are used`() {
        val gemini = LlmClientFactory.geminiSettings(LlmProperties(gemini = LlmProperties.Provider(apiKey = "key")))
        val claude = LlmClientFactory.claudeSettings(LlmProperties(claude = LlmProperties.Provider(apiKey = "key")))

        assertThat(gemini).isEqualTo(GeminiSettings(apiKey = "key"))
        assertThat(claude).isEqualTo(ClaudeSettings(apiKey = "key"))
    }

    @Test
    fun `claude's model and address can be set too`() {
        val properties =
            LlmProperties(
                provider = LlmProperties.Name.CLAUDE,
                model = "claude-sonnet-5-5",
                claude = LlmProperties.Provider(apiKey = "key", baseUrl = "http://localhost:9"),
            )

        assertThat(LlmClientFactory.claudeSettings(properties))
            .isEqualTo(ClaudeSettings(apiKey = "key", model = "claude-sonnet-5-5", baseUrl = "http://localhost:9"))
    }

    @Test
    fun `an agent's own model wins over the one for all`() {
        val properties =
            LlmProperties(
                model = "gemini-flash-latest",
                gemini = LlmProperties.Provider(apiKey = "key"),
                critic = LlmProperties.Agent(model = "gemini-flash-lite-latest"),
            )

        assertThat(LlmClientFactory.geminiSettings(properties, properties.critic).model).isEqualTo("gemini-flash-lite-latest")
        assertThat(LlmClientFactory.geminiSettings(properties, properties.writer).model).isEqualTo("gemini-flash-latest")
    }

    @Test
    fun `a blank agent model, as an unset environment variable gives, is the one for all`() {
        val properties =
            LlmProperties(
                model = "gemini-other",
                gemini = LlmProperties.Provider(apiKey = "key"),
                critic = LlmProperties.Agent(model = " "),
            )

        assertThat(LlmClientFactory.geminiSettings(properties, properties.critic).model).isEqualTo("gemini-other")
    }

    @Test
    fun `an agent on another provider takes that provider's default model, never the one for all`() {
        val properties =
            LlmProperties(
                model = "gemini-other",
                gemini = LlmProperties.Provider(apiKey = "key"),
                claude = LlmProperties.Provider(apiKey = "key"),
                critic = LlmProperties.Agent(provider = LlmProperties.Name.CLAUDE),
            )

        val llms = LlmClientFactory.forAgents(properties)

        assertThat(llms.critic).isInstanceOf(ClaudeClient::class.java)
        assertThat(llms.writer).isInstanceOf(GeminiClient::class.java)
        assertThat(LlmClientFactory.claudeSettings(properties, properties.critic).model).isEqualTo("claude-opus-5-5")
    }

    @Test
    fun `agents on the same provider and model share a client`() {
        val properties =
            LlmProperties(
                gemini = LlmProperties.Provider(apiKey = "key"),
                interviewer = LlmProperties.Agent(model = "gemini-flash-lite-latest"),
                critic = LlmProperties.Agent(model = "gemini-flash-lite-latest"),
            )

        val llms = LlmClientFactory.forAgents(properties)

        assertThat(llms.interviewer).isSameAs(llms.critic)
        assertThat(llms.writer).isSameAs(llms.default).isNotSameAs(llms.critic)
    }

    @Test
    fun `fails at the start without the key of a provider only one agent uses`() {
        val properties =
            LlmProperties(
                gemini = LlmProperties.Provider(apiKey = "key"),
                critic = LlmProperties.Agent(provider = LlmProperties.Name.CLAUDE),
            )

        assertThatThrownBy { LlmClientFactory.forAgents(properties) }.hasMessageContaining("ANTHROPIC_API_KEY")
    }

    @Test
    fun `a blank key is no key`() {
        assertThatThrownBy { LlmClientFactory.create(LlmProperties(gemini = LlmProperties.Provider(apiKey = " "))) }
            .hasMessageContaining("GEMINI_API_KEY")
    }
}
