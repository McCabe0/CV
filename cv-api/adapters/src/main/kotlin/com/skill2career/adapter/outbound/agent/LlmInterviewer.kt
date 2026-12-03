package com.skill2career.adapter.outbound.agent

import com.skill2career.adapter.outbound.agent.prompt.Prompts
import com.skill2career.adapter.outbound.agent.prompt.Schema
import com.skill2career.adapter.outbound.llm.LlmClient
import com.skill2career.adapter.outbound.llm.LlmRequest
import com.skill2career.application.cv.port.outbound.InterviewerPort
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.profile.model.Profile

// The agents, each an LLM with one job. The prompts are built each time from the profile, the answers
// and the last review, so there is no stored prompt to go stale. See decisions/agents.md.

class LlmInterviewer(
    llm: LlmClient,
) : InterviewerPort {
    private val call = AgentCall(llm)

    private data class Answer(
        val questions: List<Asked>,
    )

    private data class Asked(
        val question: String,
    )

    override fun questionsFor(profile: Profile): List<Question> =
        call.ask(
            "The interviewer",
            LlmRequest(SYSTEM, Prompts.profile(profile), SCHEMA),
            Answer::class.java,
        ) { answer -> answer.questions.mapIndexed { index, asked -> Question(index + 1, asked.question) } }

    private companion object {
        val SCHEMA = Schema.obj("questions" to Schema.array(Schema.obj("question" to Schema.string)))

        val SYSTEM =
            """
            You help a candidate get a strong CV for their target role. Read their profile and find what a
            strong CV needs that it does not say: a bullet with no number, a skill with no evidence of using
            it, a gap in the dates, a target role with no matching experience.
            Ask at most ${CvRequest.MAX_QUESTIONS} short questions, one thing each, that the candidate can
            answer in a sentence. Never ask for what the profile already says, or what the candidate has
            already answered. If they already say enough, ask none.
            """.trimIndent()
    }
}
