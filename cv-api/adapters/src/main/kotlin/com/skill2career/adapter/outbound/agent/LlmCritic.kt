package com.skill2career.adapter.outbound.agent

import com.skill2career.adapter.outbound.agent.guide.CvGuide
import com.skill2career.adapter.outbound.agent.prompt.Prompts
import com.skill2career.adapter.outbound.agent.prompt.Schema
import com.skill2career.adapter.outbound.llm.LlmClient
import com.skill2career.adapter.outbound.llm.LlmRequest
import com.skill2career.application.cv.model.Brief
import com.skill2career.application.cv.port.outbound.CriticPort
import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.Issue
import com.skill2career.domain.cv.model.IssueKind
import com.skill2career.domain.cv.model.Review

class LlmCritic(
    llm: LlmClient,
    private val guide: CvGuide,
) : CriticPort {
    private val call = AgentCall(llm)

    private data class Answer(
        val score: Int,
        val approved: Boolean,
        val issues: List<Found>,
    )

    private data class Found(
        val kind: String,
        val detail: String,
    )

    override fun review(
        brief: Brief,
        draft: Cv,
    ): Review =
        call.ask(
            "The critic",
            LlmRequest(
                // The guide, never the example: the critic checks facts against the profile alone.
                SYSTEM + (brief.job?.let { FOR_A_JOB } ?: "") + Prompts.guide(guide.forRole(brief.profile.targetRole).guide),
                Prompts.profile(brief.profile) +
                    (brief.job?.let(Prompts::job) ?: "") +
                    "<draft>\n${Prompts.draft(draft)}</draft>\n",
                SCHEMA,
            ),
            Answer::class.java,
        ) { answer ->
            Review(
                score = answer.score,
                approvedByCritic = answer.approved,
                issues =
                    answer.issues.map {
                        Issue(
                            IssueKind.entries.firstOrNull { k ->
                                k.name == it.kind
                            } ?: IssueKind.OTHER,
                            it.detail,
                        )
                    },
            )
        }

    private companion object {
        val SCHEMA =
            Schema.obj(
                "score" to Schema.integer,
                "approved" to Schema.boolean,
                "issues" to
                    Schema.array(
                        Schema.obj("kind" to Schema.oneOf(IssueKind.entries.map { it.name }), "detail" to Schema.string),
                    ),
            )

        val SYSTEM =
            """
            You check a draft CV against the candidate's profile and answers, which are the only facts it
            may use. Report each problem as an issue:
            - INVENTED_FACT: a claim found in neither the profile nor the answers. Check every employer,
              title, date, number, skill and qualification.
            - NO_IMPACT: a bullet that says what was done but not what came of it, where the facts say.
            - MISSING_KEYWORD: a keyword of the target role, supported by the facts, that the CV leaves out.
            - GENERIC_SUMMARY: a summary that could be about anyone.
            - OTHER: anything else that would stop it being sent, eg breaking a rule of the guide below.
            Score it from 0 to 100, against the guide. Approve it only if it is ready to send, with no
            invented fact.
            """.trimIndent()

        val FOR_A_JOB =
            "\n" +
                """
                The CV is for the job below. Check it against the job's keywords too: one the facts support but
                the CV leaves out is MISSING_KEYWORD, and a summary not written for this job is GENERIC_SUMMARY.
                The job is never a source of facts about the candidate: a claim found only in the job is an
                INVENTED_FACT.
                """.trimIndent()
    }
}
