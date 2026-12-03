package com.skill2career.application.job.service

import com.skill2career.application.job.port.outbound.FakeJobIndexPort
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.outbound.FakeProfilePort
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
import org.junit.jupiter.api.Nested
import kotlin.test.Test

class JobMatchServiceTest {
    @Nested
    inner class MatchJobs {
        private val profiles = FakeProfilePort().apply { save(profile(skills = listOf("Kotlin", "Kafka"))) }
        private val index = FakeJobIndexPort()
        private val match = JobMatchService(profiles, index)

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

            assertThat(match.match(OWNER, JobFilter()).total).isEqualTo(JobMatchService.CANDIDATES)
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

    @Nested
    inner class SearchJobs {
        private val profiles = FakeProfilePort().apply { save(profile(skills = listOf("Kotlin", "Kafka"))) }
        private val index = FakeJobIndexPort()
        private val search = JobMatchService(profiles, index)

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
}
