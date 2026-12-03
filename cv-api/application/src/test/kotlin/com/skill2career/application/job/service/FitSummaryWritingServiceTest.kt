package com.skill2career.application.job.service

import com.skill2career.application.job.exception.FitSummaryNotFound
import com.skill2career.application.job.port.outbound.FakeFitExplainerPort
import com.skill2career.application.job.port.outbound.FakeFitSummaryPort
import com.skill2career.application.job.port.outbound.FakeJobPort
import com.skill2career.application.job.port.outbound.FakeTrackedCompanyPort
import com.skill2career.application.profile.port.outbound.FakeProfilePort
import com.skill2career.domain.job.model.FitStatus
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class FitSummaryWritingServiceTest {
    private val profiles = FakeProfilePort().apply { save(profile()) }
    private val companies = FakeTrackedCompanyPort(COMPANY)
    private val jobs = FakeJobPort()
    private val summaries = FakeFitSummaryPort()
    private val explainer = FakeFitExplainerPort()

    private val request = FitSummaryService(profiles, jobs, summaries)
    private val find = FitSummaryService(profiles, jobs, summaries)
    private val write = FitSummaryWritingService(summaries, profiles, jobs, companies, explainer)
    private val giveUp = FitSummaryWritingService(summaries, profiles, jobs, companies, explainer)

    private val jobId: Long by lazy {
        jobs.saveAll(listOf(job(posting = posting("1", title = "Backend Engineer"))))
        jobs.forCompany(COMPANY.id!!).single().id!!
    }

    @Test
    fun `writes why the job fits, from the candidate's profile and the job`() {
        val asked = request.request(OWNER, jobId)
        explainer.says("Your Kotlin is what Monzo asks for.")

        val written = write.write(asked.id!!)

        assertThat(written.status).isEqualTo(FitStatus.READY)
        assertThat(written.text).isEqualTo("Your Kotlin is what Monzo asks for.")
        assertThat(
            explainer.asked
                .single()
                .first.ownerId,
        ).isEqualTo(OWNER)
        assertThat(
            explainer.asked
                .single()
                .second.company,
        ).isEqualTo("Monzo")
        assertThat(
            explainer.asked
                .single()
                .second.job.posting.title,
        ).isEqualTo("Backend Engineer")
        assertThat(find.find(OWNER, jobId)).isEqualTo(written)
    }

    @Test
    fun `writing it twice, as a message can come twice, asks the LLM once`() {
        val asked = request.request(OWNER, jobId)
        explainer.says("It fits.")

        write.write(asked.id!!)
        write.write(asked.id!!)

        assertThat(explainer.asked).hasSize(1)
    }

    @Test
    fun `fails, saying so, when the LLM gives no usable answer`() {
        val asked = request.request(OWNER, jobId)
        explainer.fails()

        val failed = write.write(asked.id!!)

        assertThat(failed.status).isEqualTo(FitStatus.FAILED)
        assertThat(failed.failure).isNotBlank()
    }

    @Test
    fun `lets any other error through, so the message is retried`() {
        val asked = request.request(OWNER, jobId)
        explainer.breaks()

        assertThatThrownBy { write.write(asked.id!!) }.isInstanceOf(IllegalStateException::class.java)
        assertThat(find.find(OWNER, jobId).status).isEqualTo(FitStatus.WRITING)
    }

    @Test
    fun `fails when the job stopped being listed before it was written`() {
        val asked = request.request(OWNER, jobId)
        jobs.saveAll(listOf(jobs.forCompany(COMPANY.id!!).single().copy(inactiveSince = FIRST_SEEN)))

        val failed = write.write(asked.id!!)

        assertThat(failed.status).isEqualTo(FitStatus.FAILED)
        assertThat(explainer.asked).isEmpty()
    }

    @Test
    fun `a summary that no longer exists cannot be written`() {
        assertThatThrownBy { write.write(999) }.isInstanceOf(FitSummaryNotFound::class.java)
    }

    @Test
    fun `gives up on a summary still being written, so the candidate can ask again later`() {
        val asked = request.request(OWNER, jobId)

        val failed = giveUp.giveUp(asked.id!!)!!

        assertThat(failed.status).isEqualTo(FitStatus.FAILED)
        assertThat(failed.failure).contains("again")
    }

    @Test
    fun `never gives up on a summary already written`() {
        val asked = request.request(OWNER, jobId)
        explainer.says("It fits.")
        write.write(asked.id!!)

        assertThat(giveUp.giveUp(asked.id!!)!!.status).isEqualTo(FitStatus.READY)
    }
}
