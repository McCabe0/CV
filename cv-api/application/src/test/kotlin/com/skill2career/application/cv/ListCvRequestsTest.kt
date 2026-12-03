package com.skill2career.application.cv

import com.skill2career.application.job.InMemoryJobStore
import com.skill2career.application.job.InMemoryTrackedCompanyStore
import com.skill2career.application.job.ListedJobs
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.job.model.JobFixtures.COMPANY
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class ListCvRequestsTest {
    private val requests = InMemoryCvRequestStore()
    private val jobs = InMemoryJobStore()
    private val list = ListCvRequests(requests, ListedJobs(jobs, InMemoryTrackedCompanyStore(COMPANY)))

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
        repeat(ListCvRequests.LIMIT + 5) { requests.save(CvRequest.requested(OWNER)) }

        val listed = list.list(OWNER)

        assertThat(listed).hasSize(ListCvRequests.LIMIT)
        assertThat(listed.first().summary.id).isEqualTo((ListCvRequests.LIMIT + 5).toLong())
    }
}
