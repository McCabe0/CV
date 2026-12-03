package com.skill2career.adapter.persistence.cv

import com.skill2career.adapter.messaging.OutboxEntity
import com.skill2career.adapter.messaging.OutboxRepo
import com.skill2career.adapter.messaging.RequestMessage
import com.skill2career.adapter.persistence.AnswersConverter
import com.skill2career.adapter.persistence.CvConverter
import com.skill2career.adapter.persistence.QuestionsConverter
import com.skill2career.adapter.persistence.RoundsConverter
import com.skill2career.application.cv.model.CvRequestSummary
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.profile.model.OwnerId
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
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/** The table's shape. The domain never sees it: [toDomain] and [of] translate. */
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

    fun toDomain() =
        CvRequest(
            id = id,
            ownerId = OwnerId(ownerId),
            status = status,
            questions = questions,
            answers = answers,
            rounds = rounds,
            cv = cv,
            failure = failure,
            jobId = jobId,
        )

    companion object {
        fun of(request: CvRequest) =
            CvRequestEntity(
                id = request.id,
                ownerId = request.ownerId.value,
                status = request.status,
                questions = request.questions,
                answers = request.answers,
                rounds = request.rounds,
                cv = request.cv,
                failure = request.failure,
                jobId = request.jobId,
            )
    }
}

interface CvRequestJpaRepo : JpaRepository<CvRequestEntity, Long> {
    @Query(
        """
        select new com.skill2career.application.cv.model.CvRequestSummary(r.id, r.status, r.jobId, r.createdAt)
        from CvRequestEntity r
        where r.ownerId = :ownerId
        order by r.createdAt desc, r.id desc
        """,
    )
    fun summariesFor(
        ownerId: String,
        page: Pageable,
    ): List<CvRequestSummary>
}

@Repository
@Transactional
class CvRequestJpaAdapter(
    private val repo: CvRequestJpaRepo,
    private val outbox: OutboxRepo,
) : CvRequestPort {
    override fun save(
        request: CvRequest,
        queueWork: Boolean,
    ): CvRequest {
        val entity = CvRequestEntity.of(request)
        request.id?.let { id -> repo.findById(id).ifPresent { entity.createdAt = it.createdAt } }
        val saved = repo.save(entity).toDomain()
        if (queueWork) outbox.save(OutboxEntity.work(RequestMessage(UUID.randomUUID(), saved.id!!)))
        outbox.save(OutboxEntity.progress(RequestMessage(UUID.randomUUID(), saved.id!!)))
        return saved
    }

    @Transactional(readOnly = true)
    override fun find(id: Long): CvRequest? = repo.findById(id).map { it.toDomain() }.orElse(null)

    override fun delete(id: Long) = repo.deleteById(id)

    @Transactional(readOnly = true)
    override fun summariesFor(
        ownerId: OwnerId,
        limit: Int,
    ): List<CvRequestSummary> = repo.summariesFor(ownerId.value, PageRequest.of(0, limit))
}
