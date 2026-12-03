package com.skill2career.application.job

import com.skill2career.application.profile.InMemoryProfileStore
import com.skill2career.application.profile.ProfileNotFound
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.job.model.Workplace
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class MatchJobsTest {
    private val profiles = InMemoryProfileStore().apply { save(profile(skills = listOf("Kotlin", "Kafka"))) }
    private val index = InMemoryJobIndex()
    private val match = MatchJobs(profiles, index)

    @Test
    fun `matches the candidate's skills against the jobs, best first`() {
        index.holds(listed(1, "Kotlin."), listed(2, "Kotlin and Kafka."), listed(3, "Figma."))

        val matches = match.match(OWNER, JobFilter()).jobs

        assertThat(matches.map { it.job.id }).containsExactly(2L, 1L)
        assertThat(matches.first().matchedSkills).containsExactly("Kotlin", "Kafka")
    }

    @Test
    fun `searches the index for the candidate's skills, with their filter`() {
        val filter = JobFilter(remoteOnly = true, location = "UK")

        match.match(OWNER, filter)

        assertThat(index.searches.single().terms).containsExactly("Kotlin", "Kafka")
        assertThat(index.searches.single().filter).isEqualTo(filter)
    }

    @Test
    fun `keeps to the filter`() {
        index.holds(listed(1, "Kotlin.", Workplace.REMOTE), listed(2, "Kotlin.", Workplace.ONSITE))

        val matches = match.match(OWNER, JobFilter(remoteOnly = true)).jobs

        assertThat(matches.map { it.job.id }).containsExactly(1L)
    }

    @Test
    fun `gives the page asked for, ten a page, and how many match in all`() {
        index.holds(*(1L..25L).map { listed(it, "Kotlin.") }.toTypedArray())

        val third = match.match(OWNER, JobFilter(), page = 3)

        assertThat(third.jobs).hasSize(5)
        assertThat(third.page).isEqualTo(3)
        assertThat(third.total).isEqualTo(25)
        assertThat(third.totalPages).isEqualTo(3)
    }

    @Test
    fun `ranks the best of the index's text matches, every one of them on some page`() {
        index.holds(*(1L..250L).map { listed(it, "Kotlin.") }.toTypedArray())

        assertThat(match.match(OWNER, JobFilter()).total).isEqualTo(MatchJobs.CANDIDATES)
    }

    @Test
    fun `starts at the first page`() {
        index.holds(*(1L..12L).map { listed(it, "Kotlin.") }.toTypedArray())

        assertThat(match.match(OWNER, JobFilter()).jobs).hasSize(10)
    }

    @Test
    fun `a candidate with no profile has nothing to match`() {
        assertThatThrownBy { match.match(OwnerId("stranger"), JobFilter()) }.isInstanceOf(ProfileNotFound::class.java)
    }

    private fun listed(
        id: Long,
        description: String,
        workplace: Workplace? = null,
    ) = ListedJob(job(id = id, posting = posting(externalId = "$id", description = description, workplace = workplace)), "Monzo")
}
