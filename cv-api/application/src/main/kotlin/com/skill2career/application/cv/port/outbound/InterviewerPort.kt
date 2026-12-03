package com.skill2career.application.cv.port.outbound

import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.profile.model.Profile

/** Finds what a strong CV needs but the profile does not say, as questions for the candidate. */
fun interface InterviewerPort {
    fun questionsFor(profile: Profile): List<Question>
}
