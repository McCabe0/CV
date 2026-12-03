package com.skill2career.application.cv.model

import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Profile

/**
 * Everything the writer and critic may use: the profile, with its facts. Nothing else may appear on the
 * CV. A CV for one [job] is aimed at it, but the job is never a source of facts about the candidate.
 */
data class Brief(
    val profile: Profile,
    val lastRound: Round? = null,
    val job: ListedJob? = null,
)
