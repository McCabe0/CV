package com.skill2career.adapter.outbound.persistence.cv.entity

import com.skill2career.adapter.outbound.persistence.common.converter.AnswersConverter
import com.skill2career.adapter.outbound.persistence.common.converter.CvConverter
import com.skill2career.adapter.outbound.persistence.common.converter.QuestionsConverter
import com.skill2career.adapter.outbound.persistence.common.converter.RoundsConverter
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.cv.model.Round
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

/** The table's shape. The domain never sees it: its mapper translates. */
@Entity
@Table(name = "cv_requests")
class CvRequestEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    var ownerId: String,
    @Enumerated(EnumType.STRING)
    var status: CvStatus,
    @Column(name = "questions_json")
    @Convert(converter = QuestionsConverter::class)
    var questions: List<Question>,
    @Column(name = "answers_json")
    @Convert(converter = AnswersConverter::class)
    var answers: List<Answer>,
    @Column(name = "rounds_json")
    @Convert(converter = RoundsConverter::class)
    var rounds: List<Round>,
    @Column(name = "cv_json")
    @Convert(converter = CvConverter::class)
    var cv: Cv?,
    var failure: String?,
    var jobId: Long? = null,
    var createdAt: Instant = Instant.now(),
    var updatedAt: Instant = Instant.now(),
) {
    @PrePersist
    @PreUpdate
    fun touch() {
        updatedAt = Instant.now()
    }
}
