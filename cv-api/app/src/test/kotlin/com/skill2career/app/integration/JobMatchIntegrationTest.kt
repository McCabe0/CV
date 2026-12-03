package com.skill2career.app.integration

import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.domain.job.model.Job
import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.Workplace
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import kotlin.test.Test

/**
 * Matching, as a candidate sees it: their real token, their saved profile, and jobs in postgres found by
 * its full text index. Skills no other test uses keep these jobs apart from any others in the database.
 */
class JobMatchIntegrationTest : KeycloakIntegrationBase() {
    @Autowired
    lateinit var jobs: JobPort

    @Autowired
    lateinit var companies: TrackedCompanyPort

    private val profile =
        mapOf(
            "name" to "Casey Candidate",
            "skills" to listOf("Zigbee", "Erlang"),
            "experience" to "Five years of embedded work.",
            "education" to "BSc Computer Science",
            "workHistory" to emptyList<Any>(),
        )

    private fun holds(vararg postings: JobPosting) {
        val monzo = companies.all().single { it.name == "Monzo" }
        jobs.saveAll(postings.map { Job(companyId = monzo.id!!, source = monzo.source, posting = it, firstSeenAt = Instant.now()) })
    }

    private fun posting(
        id: String,
        description: String,
        location: String? = "London",
        workplace: Workplace? = null,
    ) = JobPosting("match-$id", "Engineer $id", location, description, "https://monzo.com/careers/match-$id", workplace)

    @Test
    fun `a candidate sees the jobs that ask for their skills, best first, and can narrow them to remote`() {
        put("/profile", profile, username = CANDIDATE).expectStatus().isOk
        holds(
            posting("both", "Zigbee radios, in Erlang.", location = "Remote (UK)", workplace = Workplace.REMOTE),
            posting("one", "Zigbee radios.", workplace = Workplace.ONSITE),
            posting("none", "Figma all day."),
        )

        get("/jobs/matches", username = CANDIDATE)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.total")
            .isEqualTo(2)
            .jsonPath("$.jobs.length()")
            .isEqualTo(2)
            .jsonPath("$.jobs[0].title")
            .isEqualTo("Engineer both")
            .jsonPath("$.jobs[0].company")
            .isEqualTo("Monzo")
            .jsonPath("$.jobs[0].matchedSkills.length()")
            .isEqualTo(2)
            .jsonPath("$.jobs[1].title")
            .isEqualTo("Engineer one")

        get("/jobs/matches?remoteOnly=true&location=uk", username = CANDIDATE)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.jobs.length()")
            .isEqualTo(1)
            .jsonPath("$.jobs[0].workplace")
            .isEqualTo("REMOTE")
    }

    @Test
    fun `a candidate searches every live job, even with no profile, ten a page`() {
        holds(*(1..12).map { posting("search-$it", "Quokka wrangling.") }.toTypedArray())

        get("/jobs/search?q=quokka&page=2", username = CANDIDATE_OTHER)
            .expectStatus()
            .isOk
            .expectBody()
            .jsonPath("$.page")
            .isEqualTo(2)
            .jsonPath("$.total")
            .isEqualTo(12)
            .jsonPath("$.totalPages")
            .isEqualTo(2)
            .jsonPath("$.jobs.length()")
            .isEqualTo(2)
            .jsonPath("$.jobs[0].matchedSkills.length()")
            .isEqualTo(0)
    }

    @Test
    fun `a candidate with no profile has nothing to match`() {
        get("/jobs/matches", username = CANDIDATE_OTHER).expectStatus().isNotFound
    }
}
