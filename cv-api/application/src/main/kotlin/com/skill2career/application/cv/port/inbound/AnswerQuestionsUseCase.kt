package com.skill2career.application.cv.port.inbound

import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId

interface AnswerQuestionsUseCase {
    fun answer(
        ownerId: OwnerId,
        id: Long,
        answers: List<Answer>,
    ): CvRequest
}
