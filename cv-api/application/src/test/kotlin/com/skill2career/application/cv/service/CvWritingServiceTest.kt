package com.skill2career.application.cv.service

import com.skill2career.application.common.exception.AgentFailure
import com.skill2career.application.cv.exception.CvRequestNotFound
import com.skill2career.application.cv.model.Brief
import com.skill2career.application.cv.port.outbound.CriticPort
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.cv.port.outbound.FakeCvRequestPort
import com.skill2career.application.cv.port.outbound.InterviewerPort
import com.skill2career.application.cv.port.outbound.WriterPort
import com.skill2career.application.job.port.outbound.FakeJobPort
import com.skill2career.application.job.port.outbound.FakeListedJobPort
import com.skill2career.application.job.port.outbound.FakeTrackedCompanyPort
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.application.profile.port.outbound.FakeProfilePort
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.cv.model.CvFixtures.awaitingAnswers
import com.skill2career.domain.cv.model.CvFixtures.cv
import com.skill2career.domain.cv.model.CvFixtures.question
import com.skill2career.domain.cv.model.CvFixtures.rejected
import com.skill2career.domain.cv.model.CvFixtures.review
import com.skill2career.domain.cv.model.CvFixtures.writing
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.cv.model.Review
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import kotlin.test.Test

private fun writingService(
    requests: CvRequestPort,
    profiles: ProfilePort = FakeProfilePort(),
    interviewer: InterviewerPort = InterviewerPort { emptyList() },
    writer: WriterPort = WriterPort { error("not written in this test") },
    critic: CriticPort = CriticPort { _, _ -> error("not reviewed in this test") },
    jobs: ListedJobPort = FakeListedJobPort(FakeJobPort(), FakeTrackedCompanyPort()),
) = CvWritingService(requests, profiles, interviewer, writer, critic, jobs)

class CvWritingServiceTest {
    @Nested
    inner class AdvanceCvRequest {
        private val profiles = FakeProfilePort().apply { save(profile()) }
        private val requests = FakeCvRequestPort()
        private var drafts = 0

        private fun advance(
            id: Long,
            questions: List<Question> = emptyList(),
        ) = writingService(
            requests,
            profiles,
            interviewer = { questions },
            writer = {
                drafts++
                cv()
            },
            critic = { _, _ -> review() },
        ).advance(id)

        @Test
        fun `a new request with nothing to ask goes straight on to the writing`() {
            val id = requests.save(CvRequest.requested(OWNER)).id!!

            val request = advance(id)

            assertThat(request.status).isEqualTo(CvStatus.COMPLETED)
            assertThat(drafts).isEqualTo(1)
        }

        @Test
        fun `a new request with questions waits for the candidate, unwritten`() {
            val id = requests.save(CvRequest.requested(OWNER)).id!!

            val request = advance(id, listOf(question()))

            assertThat(request.status).isEqualTo(CvStatus.AWAITING_ANSWERS)
            assertThat(drafts).isZero()
        }

        @Test
        fun `an answered request is written`() {
            val id = requests.save(writing().copy(id = null)).id!!

            assertThat(advance(id).status).isEqualTo(CvStatus.COMPLETED)
        }

        @Test
        fun `a request already finished, or still waiting, is left as it is`() {
            val waiting = requests.save(awaitingAnswers().copy(id = null))

            assertThat(advance(waiting.id!!)).isEqualTo(waiting)
            assertThat(drafts).isZero()
        }
    }

    @Nested
    inner class InterviewCandidate {
        private val profiles = FakeProfilePort().apply { save(profile()) }
        private val requests = FakeCvRequestPort()
        private val requested = requests.save(CvRequest.requested(OWNER))

        private fun interview(interviewer: InterviewerPort) = writingService(requests, profiles, interviewer).interview(requested.id!!)

        @Test
        fun `asks the interviewer's questions about the candidate's profile`() {
            var seen: Any? = null
            val request =
                interview { profile ->
                    seen = profile
                    listOf(question(1))
                }

            assertThat(seen).isEqualTo(profiles.findByOwner(OWNER))
            assertThat(request.status).isEqualTo(CvStatus.AWAITING_ANSWERS)
            assertThat(requests.find(requested.id!!)!!.questions).containsExactly(question(1))
        }

        @Test
        fun `keeps only the first five, should the interviewer ask more`() {
            val request = interview { (1..7).map { question(it, "Question $it") } }

            assertThat(request.questions.map { it.id }).containsExactly(1, 2, 3, 4, 5)
        }

        @Test
        fun `fails the request when the interviewer gives no usable answer`() {
            val request = interview { throw AgentFailure("not json") }

            assertThat(request.status).isEqualTo(CvStatus.FAILED)
            assertThat(request.failure).isEqualTo("The interviewer failed: not json")
        }

        @Test
        fun `does nothing for a request already interviewed, so a repeated message is harmless`() {
            interview { listOf(question(1)) }
            var askedAgain = false

            val request =
                interview {
                    askedAgain = true
                    emptyList()
                }

            assertThat(askedAgain).isFalse()
            assertThat(request.status).isEqualTo(CvStatus.AWAITING_ANSWERS)
        }

        @Test
        fun `fails the request when the profile has gone`() {
            val request = writingService(requests, FakeProfilePort()).interview(requested.id!!)

            assertThat(request.status).isEqualTo(CvStatus.FAILED)
        }

        @Test
        fun `refuses a request that does not exist`() {
            val thrown = runCatching { writingService(requests, profiles).interview(999) }.exceptionOrNull()

            assertThat(thrown).isInstanceOf(CvRequestNotFound::class.java)
        }
    }

    @Nested
    inner class WriteCv {
        private val profiles = FakeProfilePort().apply { save(profile()) }
        private val requests = FakeCvRequestPort()
        private val jobs = FakeJobPort()
        private val listedJobs = FakeListedJobPort(jobs, FakeTrackedCompanyPort(COMPANY))

        /** A writer that numbers its drafts, and keeps every brief it was given. */
        private val briefs = mutableListOf<Brief>()
        private val writer =
            WriterPort { brief ->
                briefs += brief
                cv(summary = "Draft ${briefs.size}")
            }

        /** A critic that gives these reviews, in turn. */
        private fun critic(vararg reviews: Review): CriticPort {
            val next = reviews.iterator()
            return CriticPort { _, _ -> next.next() }
        }

        private fun write(
            critic: CriticPort,
            writer: WriterPort = this.writer,
            id: Long = requests.save(writing().copy(id = null)).id!!,
        ) = writingService(requests, profiles, writer = writer, critic = critic, jobs = listedJobs).write(id)

        @Test
        fun `a CV for a job gives the writer and the critic that job, with its company`() {
            jobs.saveAll(listOf(job(posting = posting("1", title = "Staff Engineer"))))
            val jobId = jobs.forCompany(COMPANY.id!!).single().id!!
            var criticBrief: Brief? = null

            write(
                CriticPort { brief, _ ->
                    criticBrief = brief
                    review()
                },
                id = requests.save(writing().copy(id = null, jobId = jobId)).id!!,
            )

            assertThat(
                briefs
                    .single()
                    .job!!
                    .job.posting.title,
            ).isEqualTo("Staff Engineer")
            assertThat(briefs.single().job!!.company).isEqualTo("Monzo")
            assertThat(criticBrief!!.job).isEqualTo(briefs.single().job)
        }

        @Test
        fun `a CV for a job that stopped being listed while it was written is still aimed at it`() {
            jobs.saveAll(listOf(job(posting = posting("1"), inactiveSince = FIRST_SEEN)))
            val jobId = jobs.forCompany(COMPANY.id!!).single().id!!

            val request = write(critic(review()), id = requests.save(writing().copy(id = null, jobId = jobId)).id!!)

            assertThat(request.status).isEqualTo(CvStatus.COMPLETED)
            assertThat(briefs.single().job).isNotNull()
        }

        @Test
        fun `a general CV gives the writer no job`() {
            write(critic(review()))

            assertThat(briefs.single().job).isNull()
        }

        @Test
        fun `finishes after one round when the critic approves the first draft`() {
            val request = write(critic(review(score = 92)))

            assertThat(request.status).isEqualTo(CvStatus.COMPLETED)
            assertThat(request.rounds).hasSize(1)
            assertThat(request.cv!!.summary).isEqualTo("Draft 1")
        }

        @Test
        fun `gives the writer the critic's last review, until a draft is approved`() {
            val firstReview = rejected(score = 60)

            val request = write(critic(firstReview, review(score = 88)))

            assertThat(request.rounds).hasSize(2)
            assertThat(briefs[0].lastRound).isNull()
            assertThat(briefs[1].lastRound).isEqualTo(Round(1, cv(summary = "Draft 1"), firstReview))
            assertThat(request.cv!!.summary).isEqualTo("Draft 2")
        }

        @Test
        fun `stops after three rounds, keeping the best scoring draft`() {
            val request = write(critic(rejected(score = 60), rejected(score = 80), rejected(score = 70)))

            assertThat(request.rounds).hasSize(3)
            assertThat(request.cv!!.summary).isEqualTo("Draft 2")
        }

        @Test
        fun `saves each round as it happens, so progress can be shown and a restart resumes`() {
            val request = write(critic(rejected(), review()))

            val saved = requests.saves.filter { it.id == request.id }
            assertThat(saved.map { it.rounds.size to it.status }).containsExactly(
                0 to CvStatus.WRITING,
                1 to CvStatus.WRITING,
                2 to CvStatus.WRITING,
                2 to CvStatus.COMPLETED,
            )
        }

        @Test
        fun `resumes after the rounds already saved, so a repeated message does not start again`() {
            val oneRoundIn = requests.save(writing().copy(id = null).withRound(Round(1, cv(summary = "Earlier"), rejected())))

            val request = write(critic(review()), id = oneRoundIn.id!!)

            assertThat(briefs).hasSize(1)
            assertThat(
                briefs
                    .single()
                    .lastRound!!
                    .draft.summary,
            ).isEqualTo("Earlier")
            assertThat(request.rounds).hasSize(2)
        }

        @Test
        fun `does nothing for a request that is not being written`() {
            val waiting = requests.save(awaitingAnswers().copy(id = null))

            val request = write(critic(), id = waiting.id!!)

            assertThat(request).isEqualTo(waiting)
            assertThat(briefs).isEmpty()
        }

        @Test
        fun `gives the writer and the critic the profile, with the candidate's answers as its facts`() {
            val withFacts = profiles.save(profiles.findByOwner(OWNER)!!.withFacts(listOf(Fact("By how much?", "By 40%"))))
            var criticBrief: Brief? = null

            write(
                CriticPort { brief, _ ->
                    criticBrief = brief
                    review()
                },
            )

            assertThat(briefs.single().profile).isEqualTo(withFacts)
            assertThat(criticBrief!!.profile.facts).containsExactly(Fact("By how much?", "By 40%"))
        }

        @Test
        fun `fails the request, keeping its rounds, when an agent gives no usable answer`() {
            val critic = critic(rejected())
            val failingSecondTime =
                WriterPort { brief ->
                    if (brief.lastRound != null) throw AgentFailure("not json")
                    writer.write(brief)
                }

            val request = write(critic, writer = failingSecondTime)

            assertThat(request.status).isEqualTo(CvStatus.FAILED)
            assertThat(request.failure).isEqualTo("The writer or critic failed: not json")
            assertThat(request.rounds).hasSize(1)
        }

        @Test
        fun `fails the request when the profile has gone`() {
            val id = requests.save(writing().copy(id = null)).id!!

            val request = writingService(requests, FakeProfilePort(), writer = writer, critic = critic(), jobs = listedJobs).write(id)

            assertThat(request.status).isEqualTo(CvStatus.FAILED)
        }

        @Test
        fun `lets other errors through, so the message is retried`() {
            val down = WriterPort { throw IllegalStateException("connection refused") }

            val thrown = runCatching { write(critic(), writer = down) }.exceptionOrNull()

            assertThat(thrown).hasMessage("connection refused")
        }

        @Test
        fun `refuses a request that does not exist`() {
            val thrown = runCatching { write(critic(), id = 999) }.exceptionOrNull()

            assertThat(thrown).isInstanceOf(CvRequestNotFound::class.java)
        }
    }

    @Nested
    inner class GiveUpOnCvRequest {
        private val requests = FakeCvRequestPort()
        private val giveUp = writingService(requests)

        @Test
        fun `fails a request whose work could not be done, saying plainly to try again later`() {
            val id = requests.save(CvRequest.requested(OWNER)).id!!

            val request = giveUp.giveUp(id)!!

            assertThat(request.status).isEqualTo(CvStatus.FAILED)
            assertThat(request.failure).isEqualTo("Our writing service is busy right now. Please try again in a few minutes.")
            assertThat(requests.find(id)).isEqualTo(request)
        }

        @Test
        fun `keeps the rounds already written, as a failed request shows how far it got`() {
            val id = requests.save(writing().copy(id = null).withRound(Round(1, cv(), review(approved = false)))).id!!

            assertThat(giveUp.giveUp(id)!!.rounds).hasSize(1)
        }

        @Test
        fun `leaves a finished request as it is`() {
            val finished = requests.save(writing().copy(id = null).withRound(Round(1, cv(), review())).completed())

            assertThat(giveUp.giveUp(finished.id!!)).isEqualTo(finished)
            assertThat(requests.find(finished.id!!)!!.status).isEqualTo(CvStatus.COMPLETED)
        }

        @Test
        fun `does nothing for a request that does not exist`() {
            assertThat(giveUp.giveUp(999)).isNull()
            assertThat(requests.saves).isEmpty()
        }
    }
}
