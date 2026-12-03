package com.skill2career.adapter.outbound.agent

import com.skill2career.adapter.outbound.agent.guide.CvGuide
import com.skill2career.adapter.outbound.agent.prompt.Prompts
import com.skill2career.adapter.outbound.agent.prompt.Schema
import com.skill2career.adapter.outbound.agent.response.CvAnswer
import com.skill2career.adapter.outbound.llm.LlmClient
import com.skill2career.adapter.outbound.llm.LlmRequest
import com.skill2career.application.cv.model.Brief
import com.skill2career.application.cv.port.outbound.WriterPort
import com.skill2career.domain.cv.model.Cv

class LlmWriter(
    llm: LlmClient,
    private val guide: CvGuide,
) : WriterPort {
    private val call = AgentCall(llm)

    override fun write(brief: Brief): Cv {
        val guidance = guide.forRole(brief.profile.targetRole)
        return call.ask(
            "The writer",
            LlmRequest(
                SYSTEM + (brief.job?.let { FOR_A_JOB } ?: "") + Prompts.guide(guidance.guide),
                Prompts.profile(brief.profile) +
                    (brief.job?.let(Prompts::job) ?: "") +
                    (guidance.example?.let(Prompts::example) ?: "") +
                    (brief.lastRound?.let(Prompts::feedback) ?: ""),
                Schema.cv,
            ),
            CvAnswer::class.java,
        ) { it.toCv() }
    }

    private companion object {
        val FOR_A_JOB =
            "\n" +
                """
                The candidate is applying for the job below: aim this CV at the job. Write the summary for it,
                put first the skills and the bullets it asks for, and use its keywords where the facts support
                them. The job is never a source of facts about the candidate: what it asks for that the profile
                does not show stays off the CV.
                """.trimIndent()

        val SYSTEM =
            """
            You write CVs, to the guide below. Use only what the profile and the candidate's answers say:
            never invent an employer, a title, a date, a number, a skill or a qualification.
            - Each bullet shows what came of the work, with a number where the facts give one.
            - Use the target role's keywords where the facts support them, for applicant tracking systems.
            - The summary is about this person and this role, in two or three sentences.
            - Leave a role's dates blank when they are not known.
            - Leave languages empty unless the role or its market needs a language.
            If an example CV is given, take its style only, never its facts: its people and numbers are invented.
            If an earlier draft and its review are given, write a new draft that fixes every issue raised.
            """.trimIndent()
    }
}
