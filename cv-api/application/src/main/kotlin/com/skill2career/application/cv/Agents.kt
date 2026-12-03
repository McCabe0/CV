package com.skill2career.application.cv

import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.cv.model.Review
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Profile

// The agents, as driven ports. The adapters implement them with an LLM. See decisions/agents.md.

/** Finds what a strong CV needs but the profile does not say, as questions for the candidate. */
fun interface Interviewer {
    fun questionsFor(profile: Profile): List<Question>
}

/** Drafts the CV. After the first round, from the critic's last review too. */
fun interface Writer {
    fun write(brief: Brief): Cv
}

/** Scores a draft against the rubric, and says what to fix. */
fun interface Critic {
    fun review(
        brief: Brief,
        draft: Cv,
    ): Review
}

/**
 * Everything the writer and critic may use: the profile, with its facts. Nothing else may appear on the
 * CV. A CV for one [job] is aimed at it, but the job is never a source of facts about the candidate.
 */
data class Brief(
    val profile: Profile,
    val lastRound: Round? = null,
    val job: ListedJob? = null,
)

/**
 * An agent gave no usable answer, even after its retry. The request fails, as asking again will not
 * help. Any other error, eg the LLM being down, is let through so the message is retried later.
 */
class AgentFailure(
    message: String,
) : RuntimeException(message)
