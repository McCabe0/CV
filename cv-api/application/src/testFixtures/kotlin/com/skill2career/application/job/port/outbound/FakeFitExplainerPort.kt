package com.skill2career.application.job.port.outbound

import com.skill2career.application.common.exception.AgentFailure
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Profile

class FakeFitExplainerPort : FitExplainerPort {
    private var answer: () -> String = { "It fits." }

    /** What it was asked to explain, in order. */
    val asked = mutableListOf<Pair<Profile, ListedJob>>()

    fun says(text: String) {
        answer = { text }
    }

    /** Gives no usable answer, as an LLM agent does after its retry. */
    fun fails() {
        answer = { throw AgentFailure("no usable answer") }
    }

    /** Breaks as an LLM that is down does, which is worth retrying. */
    fun breaks() {
        answer = { throw IllegalStateException("the LLM is down") }
    }

    override fun explain(
        profile: Profile,
        job: ListedJob,
    ): String {
        asked += profile to job
        return answer()
    }
}
