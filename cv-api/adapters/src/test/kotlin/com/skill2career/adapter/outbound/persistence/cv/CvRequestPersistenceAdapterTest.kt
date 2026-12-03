package com.skill2career.adapter.outbound.persistence.cv

import com.skill2career.adapter.common.messaging.Topics
import com.skill2career.adapter.common.messaging.message.RequestMessage
import com.skill2career.adapter.outbound.messaging.outbox.OutboxWriter
import com.skill2career.adapter.outbound.messaging.outbox.repository.OutboxRepository
import com.skill2career.adapter.outbound.persistence.PostgresTest
import com.skill2career.adapter.outbound.persistence.job.JobPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.TrackedCompanyPersistenceAdapter
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvFixtures.awaitingAnswers
import com.skill2career.domain.cv.model.CvFixtures.cv
import com.skill2career.domain.cv.model.CvFixtures.question
import com.skill2career.domain.cv.model.CvFixtures.rejected
import com.skill2career.domain.cv.model.CvFixtures.review
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Issue
import com.skill2career.domain.cv.model.IssueKind
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import org.assertj.core.api.Assertions.assertThat
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Import
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.Test

@Import(CvRequestPersistenceAdapter::class, OutboxWriter::class, JobPersistenceAdapter::class, TrackedCompanyPersistenceAdapter::class)
class CvRequestPersistenceAdapterTest : PostgresTest() {
    @Autowired
    lateinit var adapter: CvRequestPersistenceAdapter

    @Autowired
    lateinit var outbox: OutboxRepository

    @Autowired
    lateinit var jobs: JobPersistenceAdapter

    @Autowired
    lateinit var companies: TrackedCompanyPersistenceAdapter

    @Test
    fun `keeps which job a CV is for`() {
        val monzo = companies.all().single { it.name == "Monzo" }
        jobs.saveAll(listOf(job(company = monzo, posting = posting("cv-for-1"))))
        val jobId = jobs.forCompany(monzo.id!!).single().id!!

        val saved = adapter.save(CvRequest.requested(OWNER, jobId))

        assertThat(adapter.find(saved.id!!)!!.jobId).isEqualTo(jobId)
    }

    @Test
    fun `gives a new request its id`() {
        val saved = adapter.save(CvRequest.requested(OWNER))

        assertThat(saved.id).isNotNull()
        assertThat(adapter.find(saved.id!!)).isEqualTo(saved)
    }

    @Test
    fun `queues work for the cv-worker in the outbox, in the same save`() {
        val saved = adapter.save(CvRequest.requested(OWNER), queueWork = true)

        val queued = outbox.findAll().single { it.topic == Topics.CV_REQUESTED }
        assertThat(queued.messageKey).isEqualTo(saved.id.toString())
        assertThat(RequestMessage.read(queued.payload)).isEqualTo(RequestMessage(queued.eventId, saved.id!!))
        assertThat(queued.sentAt).isNull()
    }

    @Test
    fun `queues no work for a plain save`() {
        adapter.save(CvRequest.requested(OWNER))

        assertThat(outbox.findAll().map { it.topic }).doesNotContain(Topics.CV_REQUESTED)
    }

    @Test
    fun `announces every save as progress, keyed by the request, so a stream can show it`() {
        val requested = adapter.save(CvRequest.requested(OWNER))
        adapter.save(requested.asked(listOf(question(1))))

        val progress = outbox.findAll().filter { it.topic == Topics.CV_PROGRESS }
        assertThat(progress).hasSize(2)
        assertThat(progress.map { it.messageKey }.toSet()).containsExactly(requested.id.toString())
        assertThat(RequestMessage.read(progress.last().payload).requestId).isEqualTo(requested.id)
    }

    @Test
    fun `keeps every part of a finished request`() {
        val finished =
            awaitingAnswers(question(1, "By how much?"), question(2, "Which team?"))
                .copy(id = null)
                .answered(listOf(Answer(1, "By 40%")))
                .withRound(Round(1, cv(summary = "First."), rejected(55, Issue(IssueKind.INVENTED_FACT, "No such employer"))))
                .withRound(Round(2, cv(summary = "Second."), review(91)))
                .completed()

        val saved = adapter.save(finished)

        assertThat(adapter.find(saved.id!!)).isEqualTo(saved)
        assertThat(
            adapter
                .find(saved.id!!)!!
                .rounds[0]
                .review.approved,
        ).isFalse()
    }

    @Test
    fun `keeps why a request failed`() {
        val saved = adapter.save(CvRequest.requested(OWNER).failed("The interviewer failed: not json"))

        assertThat(adapter.find(saved.id!!)!!.failure).isEqualTo("The interviewer failed: not json")
    }

    @Test
    fun `saves each step over the last`() {
        val requested = adapter.save(CvRequest.requested(OWNER))

        adapter.save(requested.asked(listOf(question(1))))

        assertThat(adapter.find(requested.id!!)!!.status).isEqualTo(CvStatus.AWAITING_ANSWERS)
    }

    @Test
    fun `finds nothing for an id it does not have`() {
        assertThat(adapter.find(999_999)).isNull()
    }

    @Test
    fun `sums up an owner's requests, newest first, with their status and when each was made`() {
        val before = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        val older = adapter.save(CvRequest.requested(OWNER).failed("The writer failed"))
        val newer = adapter.save(CvRequest.requested(OWNER))

        val summaries = adapter.summariesFor(OWNER, limit = 50)

        assertThat(summaries.map { it.id }).containsExactly(newer.id, older.id)
        assertThat(summaries.map { it.status }).containsExactly(CvStatus.REQUESTED, CvStatus.FAILED)
        assertThat(summaries).allSatisfy { assertThat(it.createdAt).isAfterOrEqualTo(before) }
    }

    @Test
    fun `sums up which job each request is aimed at`() {
        val monzo = companies.all().single { it.name == "Monzo" }
        jobs.saveAll(listOf(job(company = monzo, posting = posting("summary-1"))))
        val jobId = jobs.forCompany(monzo.id!!).single().id!!
        adapter.save(CvRequest.requested(OWNER))
        adapter.save(CvRequest.requested(OWNER, jobId))

        assertThat(adapter.summariesFor(OWNER, limit = 50).map { it.jobId }).containsExactly(jobId, null)
    }

    @Test
    fun `sums up only the owner's requests`() {
        adapter.save(CvRequest.requested(OwnerId("someone-else")))
        val mine = adapter.save(CvRequest.requested(OWNER))

        assertThat(adapter.summariesFor(OWNER, limit = 50).map { it.id }).containsExactly(mine.id)
    }

    @Test
    fun `sums up no more than the limit, the newest`() {
        val saved = (1..3).map { adapter.save(CvRequest.requested(OWNER)) }

        assertThat(adapter.summariesFor(OWNER, limit = 2).map { it.id }).containsExactly(saved[2].id, saved[1].id)
    }

    @Test
    fun `keeps when a request was made as it moves on`() {
        val requested = adapter.save(CvRequest.requested(OWNER))
        val madeAt = adapter.summariesFor(OWNER, limit = 1).single().createdAt

        adapter.save(requested.asked(listOf(question(1))))

        assertThat(adapter.summariesFor(OWNER, limit = 1).single().createdAt).isEqualTo(madeAt)
    }

    @Test
    fun `deletes a request for good, and only that one`() {
        val kept = adapter.save(CvRequest.requested(OWNER).failed("kept"))
        val gone = adapter.save(CvRequest.requested(OWNER).failed("gone"))

        adapter.delete(gone.id!!)

        assertThat(adapter.find(gone.id!!)).isNull()
        assertThat(adapter.find(kept.id!!)).isNotNull()
    }
}
