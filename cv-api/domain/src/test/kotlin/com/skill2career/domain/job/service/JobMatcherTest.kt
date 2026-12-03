package com.skill2career.domain.job.service

import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Skills
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class JobMatcherTest {
    @Test
    fun `a skill is mentioned whatever its case`() {
        assertThat(JobMatcher.mentions("Build APIs in KOTLIN and Postgres", "kotlin")).isTrue()
    }

    @Test
    fun `a skill is mentioned only as a whole word, so Java is not found in JavaScript`() {
        assertThat(JobMatcher.mentions("We write JavaScript", "Java")).isFalse()
        assertThat(JobMatcher.mentions("We write Java, mostly", "Java")).isTrue()
    }

    @Test
    fun `a skill spelt with symbols is still found`() {
        assertThat(JobMatcher.mentions("Services in C# and .NET", "C#")).isTrue()
        assertThat(JobMatcher.mentions("Services in C# and .NET", ".NET")).isTrue()
        assertThat(JobMatcher.mentions("Embedded C++ work", "C++")).isTrue()
        assertThat(JobMatcher.mentions("Node.js on the edge", "node.js")).isTrue()
    }

    @Test
    fun `a job that asks for none of the skills is not a match`() {
        val listed = ListedJob(job(id = 1, posting = posting(title = "Designer", description = "Figma all day.")), "Monzo")

        assertThat(JobMatcher.rank(Skills(listOf("Kotlin")), listOf(listed))).isEmpty()
    }

    @Test
    fun `a match says which of the candidate's skills the job asks for, in the candidate's spelling`() {
        val listed = ListedJob(job(id = 1, posting = posting(description = "kotlin, postgres and kafka.")), "Monzo")

        val match = JobMatcher.rank(Skills(listOf("Kotlin", "Kafka", "React")), listOf(listed)).single()

        assertThat(match.matchedSkills).containsExactly("Kotlin", "Kafka")
        assertThat(match.company).isEqualTo("Monzo")
    }

    @Test
    fun `the job asking for more of the skills comes first`() {
        val one = listed(1, description = "Kotlin.")
        val three = listed(2, description = "Kotlin, Kafka and Postgres.")
        val two = listed(3, description = "Kotlin and Kafka.")

        val ranked = JobMatcher.rank(Skills(listOf("Kotlin", "Kafka", "Postgres")), listOf(one, three, two))

        assertThat(ranked.map { it.job.id }).containsExactly(2L, 3L, 1L)
    }

    @Test
    fun `between jobs asking for as many skills, the one naming them in its title comes first`() {
        val inText = listed(1, title = "Backend Engineer", description = "Kotlin.")
        val inTitle = listed(2, title = "Kotlin Engineer", description = "Services.")

        val ranked = JobMatcher.rank(Skills(listOf("Kotlin")), listOf(inText, inTitle))

        assertThat(ranked.map { it.job.id }).containsExactly(2L, 1L)
    }

    @Test
    fun `otherwise the newest job comes first`() {
        val older = listed(1, description = "Kotlin.")
        val newer = ListedJob(job(id = 2, posting = posting(description = "Kotlin."), firstSeenAt = FIRST_SEEN.plusSeconds(60)), "Monzo")

        val ranked = JobMatcher.rank(Skills(listOf("Kotlin")), listOf(older, newer))

        assertThat(ranked.map { it.job.id }).containsExactly(2L, 1L)
    }

    @Test
    fun `an inactive job is never a match`() {
        val gone = ListedJob(job(id = 1, posting = posting(description = "Kotlin."), inactiveSince = FIRST_SEEN), "Monzo")

        assertThat(JobMatcher.rank(Skills(listOf("Kotlin")), listOf(gone))).isEmpty()
    }

    @Test
    fun `a job found by search says which of the candidate's skills it asks for, in their spelling`() {
        val listed = ListedJob(job(id = 1, posting = posting(title = "KOTLIN Engineer", description = "We use kafka.")), "Monzo")

        val match = JobMatcher.matchOf(Skills(listOf("Kotlin", "Kafka", "Go")), listed)

        assertThat(match.matchedSkills).containsExactly("Kotlin", "Kafka")
        assertThat(match.company).isEqualTo("Monzo")
    }

    private fun listed(
        id: Long,
        title: String = "Backend Engineer",
        description: String,
    ) = ListedJob(job(id = id, posting = posting(externalId = "$id", title = title, description = description)), "Monzo")
}
