package com.skill2career.application.job.service

import com.skill2career.application.job.exception.FitSummaryNotFound
import com.skill2career.application.job.exception.JobNotFound
import com.skill2career.application.job.port.outbound.FakeFitSummaryPort
import com.skill2career.application.job.port.outbound.FakeJobPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.FakeProfilePort
import com.skill2career.domain.job.model.FitStatus
import com.skill2career.domain.job.model.FitSummary
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class FitSummaryServiceTest {
    private val profiles = FakeProfilePort().apply { save(profile()) }
    private val jobs = FakeJobPort()
    private val summaries = FakeFitSummaryPort()

    private val request = FitSummaryService(profiles, jobs, summaries)
    private val find = FitSummaryService(profiles, jobs, summaries)

    private val jobId: Long by lazy {
        jobs.saveAll(listOf(job(posting = posting("1", title = "Backend Engineer"))))
        jobs.forCompany(COMPANY.id!!).single().id!!
    }

    @Test
    fun `asking for a job's summary queues it to be written`() {
        val asked = request.request(OWNER, jobId)

        assertThat(asked.status).isEqualTo(FitStatus.WRITING)
        assertThat(summaries.queued).containsExactly(asked.id)
    }

    @Test
    fun `asking again gives the summary already asked for, never writing a second`() {
        val first = request.request(OWNER, jobId)

        val second = request.request(OWNER, jobId)

        assertThat(second).isEqualTo(first)
        assertThat(summaries.queued).containsExactly(first.id)
    }

    @Test
    fun `asking again after it failed writes it afresh`() {
        val failed = summaries.save(FitSummary(ownerId = OWNER, jobId = jobId).failed("busy"))

        val again = request.request(OWNER, jobId)

        assertThat(again.id).isEqualTo(failed.id)
        assertThat(again.status).isEqualTo(FitStatus.WRITING)
        assertThat(summaries.queued).containsExactly(failed.id)
    }

    @Test
    fun `each candidate has their own summary of a job`() {
        profiles.save(profile(ownerId = OwnerId("other")))
        val mine = request.request(OWNER, jobId)

        val theirs = request.request(OwnerId("other"), jobId)

        assertThat(theirs.id).isNotEqualTo(mine.id)
    }

    @Test
    fun `a job we do not have, or that is no longer listed, has no summary`() {
        jobs.saveAll(listOf(job(posting = posting("2"), inactiveSince = FIRST_SEEN)))
        val gone = jobs.forCompany(COMPANY.id!!).single { !it.active }.id!!

        assertThatThrownBy { request.request(OWNER, 999) }.isInstanceOf(JobNotFound::class.java)
        assertThatThrownBy { request.request(OWNER, gone) }.isInstanceOf(JobNotFound::class.java)
        assertThat(summaries.queued).isEmpty()
    }

    @Test
    fun `a candidate with no profile cannot ask`() {
        assertThatThrownBy { request.request(OwnerId("stranger"), jobId) }.isInstanceOf(ProfileNotFound::class.java)
    }

    @Test
    fun `a candidate finds their summary of a job`() {
        val asked = request.request(OWNER, jobId)

        assertThat(find.find(OWNER, jobId)).isEqualTo(asked)
    }

    @Test
    fun `another candidate's summary is not found`() {
        request.request(OWNER, jobId)

        assertThatThrownBy { find.find(OwnerId("other"), jobId) }.isInstanceOf(FitSummaryNotFound::class.java)
    }
}
