package com.skill2career.application.job

import com.skill2career.application.profile.InMemoryProfileStore
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class SearchJobsTest {
    private val profiles = InMemoryProfileStore().apply { save(profile(skills = listOf("Kotlin", "Kafka"))) }
    private val index = InMemoryJobIndex()
    private val search = SearchJobs(profiles, index)

    @Test
    fun `finds the jobs matching what the candidate typed, even ones outside their skills`() {
        index.holds(listed(1, "Designer", "Figma."), listed(2, "Engineer", "Kotlin."))

        val found = search.search(OWNER, "designer", JobFilter())

        assertThat(found.jobs.map { it.job.id }).containsExactly(1L)
    }

    @Test
    fun `says which of the candidate's skills each job asks for`() {
        index.holds(listed(1, "Backend Engineer", "Kotlin and Kafka."), listed(2, "Backend Engineer", "Go."))

        val found = search.search(OWNER, "backend", JobFilter()).jobs

        assertThat(found.map { it.matchedSkills }).containsExactly(listOf("Kotlin", "Kafka"), emptyList())
    }

    @Test
    fun `asks the index for the page the candidate is on, with their filter`() {
        val filter = JobFilter(remoteOnly = true, location = "UK")

        search.search(OWNER, " backend ", filter, page = 3)

        with(index.finds.single()) {
            assertThat(text).isEqualTo("backend")
            assertThat(this.filter).isEqualTo(filter)
            assertThat(offset).isEqualTo(20)
            assertThat(limit).isEqualTo(10)
        }
    }

    @Test
    fun `gives the page and how many match in all`() {
        index.holds(*(1L..23L).map { listed(it, "Engineer", "Go.") }.toTypedArray())

        val third = search.search(OWNER, "engineer", JobFilter(), page = 3)

        assertThat(third.jobs.map { it.job.id }).containsExactly(21L, 22L, 23L)
        assertThat(third.page).isEqualTo(3)
        assertThat(third.total).isEqualTo(23)
    }

    @Test
    fun `works for a candidate with no profile, with no skills to say`() {
        index.holds(listed(1, "Engineer", "Kotlin."))

        val found = search.search(OwnerId("stranger"), "engineer", JobFilter()).jobs

        assertThat(found.single().matchedSkills).isEmpty()
    }

    @Test
    fun `finds nothing for nothing typed, without asking the index`() {
        index.holds(listed(1, "Engineer", "Kotlin."))

        val found = search.search(OWNER, "  ", JobFilter())

        assertThat(found.jobs).isEmpty()
        assertThat(found.total).isZero()
        assertThat(index.finds).isEmpty()
    }

    private fun listed(
        id: Long,
        title: String,
        description: String,
    ) = ListedJob(job(id = id, posting = posting(externalId = "$id", title = title, description = description)), "Monzo")
}
