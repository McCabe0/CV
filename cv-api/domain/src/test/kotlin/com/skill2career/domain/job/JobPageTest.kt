package com.skill2career.domain.job

import com.skill2career.domain.job.JobFixtures.job
import com.skill2career.domain.job.JobFixtures.posting
import com.skill2career.domain.profile.Skills
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class JobPageTest {
    private val matches = (1L..23L).map { JobMatch(job(id = it, posting = posting(externalId = "$it")), "Monzo", listOf("Kotlin")) }

    @Test
    fun `a page is ten jobs, numbered from one`() {
        val second = JobPage.of(matches, page = 2)

        assertThat(second.jobs.map { it.job.id }).containsExactlyElementsOf(11L..20L)
        assertThat(second.page).isEqualTo(2)
        assertThat(second.total).isEqualTo(23)
        assertThat(second.totalPages).isEqualTo(3)
    }

    @Test
    fun `the last page has what is left`() {
        assertThat(JobPage.of(matches, page = 3).jobs.map { it.job.id }).containsExactly(21L, 22L, 23L)
    }

    @Test
    fun `a page past the last is empty, still saying how many there are`() {
        val past = JobPage.of(matches, page = 4)

        assertThat(past.jobs).isEmpty()
        assertThat(past.total).isEqualTo(23)
        assertThat(past.totalPages).isEqualTo(3)
    }

    @Test
    fun `no jobs is no pages`() {
        assertThat(JobPage.of(emptyList(), page = 1).totalPages).isZero()
    }

    @Test
    fun `whole pages are counted exactly`() {
        assertThat(JobPage.of(matches.take(20), page = 1).totalPages).isEqualTo(2)
    }

    @Test
    fun `says where a page starts`() {
        assertThat(JobPage.offset(1)).isZero()
        assertThat(JobPage.offset(3)).isEqualTo(20)
    }

    @Test
    fun `a page is between the first and the last allowed`() {
        assertThatThrownBy { JobPage.offset(0) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { JobPage.offset(JobPage.MAX_PAGE + 1) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThat(JobPage.offset(JobPage.MAX_PAGE)).isEqualTo((JobPage.MAX_PAGE - 1) * JobPage.SIZE)
    }

    @Test
    fun `a job found by search says which of the candidate's skills it asks for, in their spelling`() {
        val listed = ListedJob(job(id = 1, posting = posting(title = "KOTLIN Engineer", description = "We use kafka.")), "Monzo")

        val match = Matching.matchOf(Skills(listOf("Kotlin", "Kafka", "Go")), listed)

        assertThat(match.matchedSkills).containsExactly("Kotlin", "Kafka")
        assertThat(match.company).isEqualTo("Monzo")
    }
}
