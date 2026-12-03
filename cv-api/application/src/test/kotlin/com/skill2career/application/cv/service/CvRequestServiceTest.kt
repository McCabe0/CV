package com.skill2career.application.cv.service

import com.skill2career.application.cv.exception.CvRequestNotFinished
import com.skill2career.application.cv.exception.CvRequestNotFound
import com.skill2career.application.cv.port.inbound.ListCvRequestsUseCase
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.cv.port.outbound.FakeCvRequestPort
import com.skill2career.application.job.exception.JobNotFound
import com.skill2career.application.job.port.outbound.FakeJobPort
import com.skill2career.application.job.port.outbound.FakeListedJobPort
import com.skill2career.application.job.port.outbound.FakeTrackedCompanyPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.FakeProfilePort
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.domain.cv.model.Answer
import com.skill2career.domain.cv.model.CvFixtures.awaitingAnswers
import com.skill2career.domain.cv.model.CvFixtures.cv
import com.skill2career.domain.cv.model.CvFixtures.question
import com.skill2career.domain.cv.model.CvFixtures.review
import com.skill2career.domain.cv.model.CvFixtures.writing
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import kotlin.test.Test

private fun requestService(
    requests: CvRequestPort,
    profiles: ProfilePort = FakeProfilePort(),
    jobs: JobPort = FakeJobPort(),
    companies: TrackedCompanyPort = FakeTrackedCompanyPort(),
) = CvRequestService(requests, profiles, jobs, FakeListedJobPort(jobs, companies))

class CvRequestServiceTest {
    @Nested
    inner class RequestCv {
        private val profiles = FakeProfilePort()
        private val requests = FakeCvRequestPort()
        private val jobs = FakeJobPort()
        private val requestCv = requestService(requests, profiles, jobs)

        @Test
        fun `starts a request for a candidate with a profile`() {
            profiles.save(profile())

            val request = requestCv.request(OWNER)

            assertThat(request.id).isNotNull()
            assertThat(request.status).isEqualTo(CvStatus.REQUESTED)
            assertThat(request.jobId).isNull()
            assertThat(requests.find(request.id!!)).isEqualTo(request)
        }

        @Test
        fun `queues the new request for the cv-worker, in the same save`() {
            profiles.save(profile())

            val request = requestCv.request(OWNER)

            assertThat(requests.queued).containsExactly(request.id)
        }

        @Test
        fun `needs a profile, as the CV is written only from it`() {
            assertThatThrownBy { requestCv.request(OWNER) }.isInstanceOf(ProfileNotFound::class.java)
        }

        @Test
        fun `starts a CV for one listed job, to be aimed at it`() {
            profiles.save(profile())
            jobs.saveAll(listOf(job(posting = posting("1"))))
            val jobId = jobs.forCompany(COMPANY.id!!).single().id!!

            val request = requestCv.request(OWNER, jobId)

            assertThat(request.jobId).isEqualTo(jobId)
            assertThat(requests.queued).containsExactly(request.id)
        }

        @Test
        fun `a CV for a job we do not have, or no longer listed, is not started`() {
            profiles.save(profile())
            jobs.saveAll(listOf(job(posting = posting("1"), inactiveSince = FIRST_SEEN)))
            val gone = jobs.forCompany(COMPANY.id!!).single().id!!

            assertThatThrownBy { requestCv.request(OWNER, 999) }.isInstanceOf(JobNotFound::class.java)
            assertThatThrownBy { requestCv.request(OWNER, gone) }.isInstanceOf(JobNotFound::class.java)
            assertThat(requests.queued).isEmpty()
        }

        @Test
        fun `finds the owner's own request`() {
            val saved = requests.save(awaitingAnswers().copy(id = null))

            assertThat(requestCv.find(OWNER, saved.id!!)).isEqualTo(saved)
        }

        @Test
        fun `never shows one candidate another's request, as if it did not exist`() {
            val saved = requests.save(awaitingAnswers().copy(id = null))

            assertThatThrownBy { requestCv.find(OwnerId("someone-else"), saved.id!!) }
                .isInstanceOf(CvRequestNotFound::class.java)
            assertThatThrownBy { requestCv.find(OWNER, 999) }.isInstanceOf(CvRequestNotFound::class.java)
        }
    }

    @Nested
    inner class ListCvRequests {
        private val requests = FakeCvRequestPort()
        private val jobs = FakeJobPort()
        private val list = requestService(requests, jobs = jobs, companies = FakeTrackedCompanyPort(COMPANY))

        @Test
        fun `lists the candidate's CV request, with its status`() {
            val request = requests.save(CvRequest.requested(OWNER))

            val listed = list.list(OWNER)

            assertThat(listed.map { it.summary.id }).containsExactly(request.id)
            assertThat(listed.single().summary.status).isEqualTo(CvStatus.REQUESTED)
        }

        @Test
        fun `says which job a CV is aimed at, with its title and company`() {
            jobs.saveAll(listOf(job(posting = posting("1", title = "Backend Engineer"))))
            val jobId = jobs.forCompany(COMPANY.id!!).single().id!!
            requests.save(CvRequest.requested(OWNER, jobId))

            val job = list.list(OWNER).single().job!!

            assertThat(job.job.id).isEqualTo(jobId)
            assertThat(job.job.posting.title).isEqualTo("Backend Engineer")
            assertThat(job.company).isEqualTo(COMPANY.name)
        }

        @Test
        fun `a general CV is aimed at no job`() {
            requests.save(CvRequest.requested(OWNER))

            assertThat(list.list(OWNER).single().job).isNull()
        }

        @Test
        fun `still lists a CV whose job we no longer have, keeping the job's id`() {
            requests.save(CvRequest.requested(OWNER, jobId = 999))

            val listed = list.list(OWNER).single()

            assertThat(listed.summary.jobId).isEqualTo(999)
            assertThat(listed.job).isNull()
        }

        @Test
        fun `lists newest first, only the candidate's own`() {
            val older = requests.save(CvRequest.requested(OWNER))
            requests.save(CvRequest.requested(OwnerId("someone-else")))
            val newer = requests.save(CvRequest.requested(OWNER))

            assertThat(list.list(OWNER).map { it.summary.id }).containsExactly(newer.id, older.id)
        }

        @Test
        fun `lists at most the newest fifty`() {
            repeat(ListCvRequestsUseCase.LIMIT + 5) { requests.save(CvRequest.requested(OWNER)) }

            val listed = list.list(OWNER)

            assertThat(listed).hasSize(ListCvRequestsUseCase.LIMIT)
            assertThat(listed.first().summary.id).isEqualTo((ListCvRequestsUseCase.LIMIT + 5).toLong())
        }
    }

    @Nested
    inner class AnswerQuestions {
        private val profiles = FakeProfilePort().apply { save(profile()) }
        private val requests = FakeCvRequestPort()
        private val waiting = requests.save(awaitingAnswers(question(1, "By how much?"), question(2, "Which team?")).copy(id = null))
        private val answerQuestions = requestService(requests, profiles)

        @Test
        fun `keeps the candidate's answers and moves on to writing`() {
            val request = answerQuestions.answer(OWNER, waiting.id!!, listOf(Answer(1, "By 40%")))

            assertThat(request.status).isEqualTo(CvStatus.WRITING)
            assertThat(requests.find(waiting.id!!)!!.answers).containsExactly(Answer(1, "By 40%"), Answer(2, null))
        }

        @Test
        fun `queues the answered request for the cv-worker to write`() {
            answerQuestions.answer(OWNER, waiting.id!!, emptyList())

            assertThat(requests.queued).containsExactly(waiting.id)
        }

        @Test
        fun `saves the answers to the profile as facts, so a later CV uses them too`() {
            answerQuestions.answer(OWNER, waiting.id!!, listOf(Answer(1, "By 40%"), Answer(2, " ")))

            assertThat(profiles.findByOwner(OWNER)!!.facts).containsExactly(Fact("By how much?", "By 40%"))
        }

        @Test
        fun `only lets the owner answer`() {
            assertThatThrownBy { answerQuestions.answer(OwnerId("someone-else"), waiting.id!!, emptyList()) }
                .isInstanceOf(CvRequestNotFound::class.java)
            assertThat(requests.find(waiting.id!!)!!.status).isEqualTo(CvStatus.AWAITING_ANSWERS)
        }

        @Test
        fun `changes nothing when the answers are refused`() {
            assertThatThrownBy { answerQuestions.answer(OWNER, waiting.id!!, listOf(Answer(9, "To nothing asked"))) }
                .isInstanceOf(IllegalArgumentException::class.java)
            assertThat(profiles.findByOwner(OWNER)!!.facts).isEmpty()
        }
    }

    @Nested
    inner class DeleteCvRequest {
        private val requests = FakeCvRequestPort()
        private val delete = requestService(requests)

        @Test
        fun `deletes a completed CV request for good`() {
            val completed = requests.save(writing().copy(id = null).withRound(Round(1, cv(), review())).completed())

            delete.delete(OWNER, completed.id!!)

            assertThat(requests.find(completed.id!!)).isNull()
        }

        @Test
        fun `refuses one still being written, keeping it`() {
            val writing = requests.save(writing().copy(id = null))
            assertThatThrownBy { delete.delete(OWNER, writing.id!!) }.isInstanceOf(CvRequestNotFinished::class.java)
            assertThat(requests.find(writing.id!!)).isNotNull()
        }

        @Test
        fun `will not delete another candidate's, nor say it is there`() {
            val theirs = requests.save(writing().copy(id = null, ownerId = OwnerId("someone-else")).failed("gave up"))

            assertThatThrownBy { delete.delete(OWNER, theirs.id!!) }.isInstanceOf(CvRequestNotFound::class.java)
            assertThat(requests.find(theirs.id!!)).isNotNull()
        }
    }
}
