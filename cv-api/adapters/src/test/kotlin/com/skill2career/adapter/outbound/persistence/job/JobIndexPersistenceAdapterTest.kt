package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.adapter.outbound.persistence.PostgresTest
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.TrackedCompany
import com.skill2career.domain.job.model.Workplace
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Import
import kotlin.test.Test

@Import(JobIndexPersistenceAdapter::class, JobPersistenceAdapter::class, TrackedCompanyPersistenceAdapter::class)
class JobIndexPersistenceAdapterTest : PostgresTest() {
    @Autowired
    lateinit var index: JobIndexPersistenceAdapter

    @Autowired
    lateinit var jobs: JobPersistenceAdapter

    @Autowired
    lateinit var companies: TrackedCompanyPersistenceAdapter

    @Autowired
    lateinit var entities: EntityManager

    private val monzo: TrackedCompany by lazy { companies.all().single { it.name == "Monzo" } }
    private val gitlab: TrackedCompany by lazy { companies.all().single { it.name == "GitLab" } }

    private fun holds(vararg postings: Pair<TrackedCompany, JobPosting>) {
        jobs.saveAll(postings.map { (company, posting) -> job(company = company, posting = posting) })
        entities.flush()
    }

    private fun search(
        vararg terms: String,
        filter: JobFilter = JobFilter(),
        limit: Int = 50,
    ) = index.search(terms.toList(), filter, limit)

    @Test
    fun `finds the jobs that mention any of the terms, in the title or description, with their company`() {
        holds(
            monzo to posting("1", title = "Kotlin Engineer", description = "Payments."),
            gitlab to posting("2", title = "Backend Engineer", description = "We use Go and Postgres."),
            monzo to posting("3", title = "Designer", description = "Figma."),
        )

        val found = search("kotlin", "Postgres")

        assertThat(found.map { it.job.posting.externalId }).containsExactlyInAnyOrder("1", "2")
        assertThat(found.single { it.job.posting.externalId == "2" }.company).isEqualTo("GitLab")
    }

    @Test
    fun `finds a term of more than one word as a phrase`() {
        holds(
            monzo to posting("1", description = "Spring Boot services."),
            monzo to posting("2", description = "Spring cleaning, then boot camp."),
        )

        assertThat(search("Spring Boot").map { it.job.posting.externalId }).containsExactly("1")
    }

    @Test
    fun `takes a term with search syntax in it as plain words`() {
        holds(monzo to posting("1", description = "Kotlin."))

        assertThat(search("\"Kotlin", "-or- & | !")).hasSize(1)
    }

    @Test
    fun `never finds an inactive job`() {
        jobs.saveAll(listOf(job(company = monzo, posting = posting("1", description = "Kotlin."), inactiveSince = FIRST_SEEN)))
        entities.flush()

        assertThat(search("Kotlin")).isEmpty()
    }

    @Test
    fun `remote only finds just the jobs whose board says they are remote`() {
        holds(
            monzo to posting("1", description = "Kotlin.", workplace = Workplace.REMOTE),
            monzo to posting("2", description = "Kotlin.", workplace = Workplace.HYBRID),
            monzo to posting("3", description = "Kotlin.", workplace = null),
        )

        assertThat(search("Kotlin", filter = JobFilter(remoteOnly = true)).map { it.job.posting.externalId }).containsExactly("1")
    }

    @Test
    fun `a location finds the jobs whose location names it, whatever its case, taking its symbols as written`() {
        holds(
            monzo to posting("1", description = "Kotlin.", location = "Cardiff, London or Remote (UK)"),
            monzo to posting("2", description = "Kotlin.", location = "Dublin"),
            monzo to posting("3", description = "Kotlin.", location = null),
            monzo to posting("4", description = "Kotlin.", location = "100% remote"),
        )

        assertThat(search("Kotlin", filter = JobFilter(location = "london")).map { it.job.posting.externalId }).containsExactly("1")
        assertThat(search("Kotlin", filter = JobFilter(location = "%")).map { it.job.posting.externalId }).containsExactly("4")
    }

    @Test
    fun `the best text match comes first, and no more than the limit`() {
        holds(
            monzo to posting("1", title = "Engineer", description = "Some Kotlin."),
            monzo to posting("2", title = "Kotlin Engineer", description = "Kotlin, Kotlin and Kafka."),
            monzo to posting("3", title = "Engineer", description = "Kotlin and Kafka."),
        )

        assertThat(search("Kotlin", "Kafka", limit = 2).map { it.job.posting.externalId }).containsExactly("2", "3")
    }

    @Test
    fun `finds nothing for no terms`() {
        holds(monzo to posting("1"))

        assertThat(search()).isEmpty()
    }

    private fun find(
        text: String,
        filter: JobFilter = JobFilter(),
        offset: Int = 0,
        limit: Int = 10,
    ) = index.find(text, filter, offset, limit)

    private fun ids(found: com.skill2career.application.job.model.FoundJobs) = found.jobs.map { it.job.posting.externalId }

    @Test
    fun `finds what a candidate typed as every word, whatever its case, with its company`() {
        holds(
            monzo to posting("1", title = "Backend Engineer", description = "Kotlin."),
            gitlab to posting("2", title = "Frontend Engineer", description = "React."),
            monzo to posting("3", title = "Designer", description = "Backend systems, in Figma."),
        )

        val found = find("BACKEND engineer")

        assertThat(ids(found)).containsExactly("1")
        assertThat(found.jobs.single().company).isEqualTo("Monzo")
        assertThat(found.total).isEqualTo(1)
    }

    @Test
    fun `takes or, quotes and a minus as a web search engine would`() {
        holds(
            monzo to posting("1", description = "Kotlin."),
            monzo to posting("2", description = "React."),
            monzo to posting("3", description = "Spring Boot, then Kotlin."),
        )

        assertThat(ids(find("kotlin or react"))).containsExactlyInAnyOrder("1", "2", "3")
        assertThat(ids(find("\"spring boot\""))).containsExactly("3")
        assertThat(ids(find("kotlin -spring"))).containsExactly("1")
    }

    @Test
    fun `takes anything typed as words, never as sql or broken syntax`() {
        holds(monzo to posting("1", description = "Kotlin."))

        assertThat(ids(find("kotlin'; DROP TABLE jobs; --"))).isEmpty()
        assertThat(find("& | ! ( :*").jobs).isEmpty()
        assertThat(ids(find("kotlin"))).containsExactly("1")
    }

    @Test
    fun `gives the page after the offset, best match first, and how many match in all`() {
        holds(
            monzo to posting("1", title = "Engineer", description = "Some Kotlin."),
            monzo to posting("2", title = "Kotlin Engineer", description = "Kotlin, Kotlin."),
            monzo to posting("3", title = "Kotlin Engineer", description = "Kotlin."),
            monzo to posting("4", title = "Designer", description = "Figma."),
        )

        val second = find("kotlin", offset = 1, limit = 1)

        assertThat(ids(second)).containsExactly("3")
        assertThat(second.total).isEqualTo(3)
    }

    @Test
    fun `a page past the last finds no jobs, still counting them all`() {
        holds(monzo to posting("1", description = "Kotlin."))

        val past = find("kotlin", offset = 10)

        assertThat(past.jobs).isEmpty()
        assertThat(past.total).isEqualTo(1)
    }

    @Test
    fun `keeps to the filter, and never finds an inactive job`() {
        holds(
            monzo to posting("1", description = "Kotlin.", workplace = Workplace.REMOTE, location = "London"),
            monzo to posting("2", description = "Kotlin.", workplace = Workplace.ONSITE, location = "London"),
            monzo to posting("3", description = "Kotlin.", workplace = Workplace.REMOTE, location = "Dublin"),
        )
        jobs.saveAll(listOf(job(company = monzo, posting = posting("4", description = "Kotlin."), inactiveSince = FIRST_SEEN)))
        entities.flush()

        val found = find("kotlin", filter = JobFilter(remoteOnly = true, location = "london"))

        assertThat(ids(found)).containsExactly("1")
        assertThat(found.total).isEqualTo(1)
    }
}
