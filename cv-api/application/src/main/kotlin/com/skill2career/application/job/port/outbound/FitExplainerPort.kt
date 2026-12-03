package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Profile

/** An agent, as a driven port: says, in a few sentences, why [job] fits the candidate whose [profile] it is. */
fun interface FitExplainerPort {
    fun explain(
        profile: Profile,
        job: ListedJob,
    ): String
}
