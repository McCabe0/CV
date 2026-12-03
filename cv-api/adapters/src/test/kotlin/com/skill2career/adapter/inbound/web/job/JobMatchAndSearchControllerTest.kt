package com.skill2career.adapter.inbound.web.job

import com.skill2career.adapter.inbound.web.common.ApiExceptionHandler
import com.skill2career.adapter.inbound.web.common.security.SecurityConfiguration
import com.skill2career.application.job.port.inbound.MatchJobsUseCase
import com.skill2career.application.job.port.inbound.SearchJobsUseCase
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobFixtures.FIRST_SEEN
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.JobMatch
import com.skill2career.domain.job.model.JobPage
import com.skill2career.domain.job.model.Workplace
import com.skill2career.domain.profile.model.OwnerId
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import kotlin.test.Test

@WebMvcTest(JobMatchController::class, JobSearchController::class)
@Import(SecurityConfiguration::class, ApiExceptionHandler::class)
class JobMatchAndSearchControllerTest {
    companion object {
        const val SUB = "candidate-sub"
        val OWNER = OwnerId(SUB)
    }

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean
    lateinit var matchJobs: MatchJobsUseCase

    @MockitoBean
    lateinit var searchJobs: SearchJobsUseCase

    @MockitoBean
    lateinit var jwtDecoder: JwtDecoder

    private fun candidate() = jwt().jwt { it.subject(SUB) }.authorities(SimpleGrantedAuthority("ROLE_CANDIDATE"))

    private val match =
        JobMatch(
            job =
                job(
                    id = 42,
                    posting =
                        posting(
                            title = "Backend Engineer",
                            location = "London or Remote (UK)",
                            applyUrl = "https://monzo.com/careers/4001",
                            workplace = Workplace.REMOTE,
                        ),
                ),
            company = "Monzo",
            matchedSkills = listOf("Kotlin", "Kafka"),
        )

    private fun page(
        vararg matches: JobMatch,
        page: Int = 1,
        total: Int = matches.size,
    ) = JobPage(matches.toList(), page, total)

    @Test
    fun `returns a page of the signed in candidate's matches, each linking to the company's own page`() {
        whenever(matchJobs.match(OWNER, JobFilter(), 1)).thenReturn(page(match, total = 23))

        mockMvc
            .perform(get("/jobs/matches").with(candidate()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.pageSize").value(10))
            .andExpect(jsonPath("$.total").value(23))
            .andExpect(jsonPath("$.totalPages").value(3))
            .andExpect(jsonPath("$.jobs[0].id").value(42))
            .andExpect(jsonPath("$.jobs[0].title").value("Backend Engineer"))
            .andExpect(jsonPath("$.jobs[0].company").value("Monzo"))
            .andExpect(jsonPath("$.jobs[0].location").value("London or Remote (UK)"))
            .andExpect(jsonPath("$.jobs[0].workplace").value("REMOTE"))
            .andExpect(jsonPath("$.jobs[0].applyUrl").value("https://monzo.com/careers/4001"))
            .andExpect(jsonPath("$.jobs[0].matchedSkills[1]").value("Kafka"))
            .andExpect(jsonPath("$.jobs[0].firstSeenAt").value(FIRST_SEEN.toString()))
            .andExpect(jsonPath("$.jobs[0].description").doesNotExist())
    }

    @Test
    fun `narrows to remote jobs in a place, on the page asked for`() {
        whenever(matchJobs.match(any(), any(), any())).thenReturn(page(page = 2))

        mockMvc
            .perform(
                get("/jobs/matches")
                    .param("remoteOnly", "true")
                    .param("location", "UK")
                    .param("page", "2")
                    .with(candidate()),
            ).andExpect(status().isOk)

        verify(matchJobs).match(OWNER, JobFilter(remoteOnly = true, location = "UK"), 2)
    }

    @Test
    fun `gives a job whose board does not say where it is done no workplace`() {
        whenever(matchJobs.match(any(), any(), any()))
            .thenReturn(page(match.copy(job = job(id = 7, posting = posting(workplace = null)))))

        mockMvc
            .perform(get("/jobs/matches").with(candidate()))
            .andExpect(jsonPath("$.jobs[0].workplace").doesNotExist())
    }

    @Test
    fun `refuses a location longer than any place`() {
        mockMvc
            .perform(get("/jobs/matches").param("location", "x".repeat(101)).with(candidate()))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(matchJobs)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1", "1001", "two"])
    fun `refuses a page that is not one from 1 to 1000`(page: String) {
        mockMvc
            .perform(get("/jobs/matches").param("page", page).with(candidate()))
            .andExpect(status().isBadRequest)
        mockMvc
            .perform(get("/jobs/search").param("q", "kotlin").param("page", page).with(candidate()))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(matchJobs, searchJobs)
    }

    @Test
    fun `says not found when the candidate has no profile to match`() {
        whenever(matchJobs.match(any(), any(), any())).thenThrow(ProfileNotFound(OWNER))

        mockMvc
            .perform(get("/jobs/matches").with(candidate()))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.detail").value("You have no profile yet."))
    }

    @Test
    fun `searches every live job for what the candidate typed, a page at a time`() {
        whenever(searchJobs.search(any(), any(), any(), any())).thenReturn(page(match, page = 2, total = 11))

        mockMvc
            .perform(
                get("/jobs/search")
                    .param("q", "backend engineer")
                    .param("remoteOnly", "true")
                    .param("location", "UK")
                    .param("page", "2")
                    .with(candidate()),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.jobs[0].title").value("Backend Engineer"))

        verify(searchJobs).search(OWNER, "backend engineer", JobFilter(remoteOnly = true, location = "UK"), 2)
    }

    @Test
    fun `starts a search at the first page`() {
        whenever(searchJobs.search(any(), any(), any(), any())).thenReturn(page())

        mockMvc.perform(get("/jobs/search").param("q", "kotlin").with(candidate())).andExpect(status().isOk)

        verify(searchJobs).search(eq(OWNER), eq("kotlin"), eq(JobFilter()), eq(1))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun `refuses a search for nothing`(q: String) {
        mockMvc
            .perform(get("/jobs/search").param("q", q).with(candidate()))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(searchJobs)
    }

    @Test
    fun `refuses a search with no words, or too many`() {
        mockMvc.perform(get("/jobs/search").with(candidate())).andExpect(status().isBadRequest)
        mockMvc
            .perform(get("/jobs/search").param("q", "x".repeat(201)).with(candidate()))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(searchJobs)
    }

    @Test
    fun `refuses a user who is not a candidate`() {
        mockMvc
            .perform(get("/jobs/matches").with(jwt().jwt { it.subject(SUB) }))
            .andExpect(status().isForbidden)
        mockMvc
            .perform(get("/jobs/search").param("q", "kotlin").with(jwt().jwt { it.subject(SUB) }))
            .andExpect(status().isForbidden)
    }

    @Test
    fun `refuses a request with no token`() {
        mockMvc.perform(get("/jobs/matches")).andExpect(status().isUnauthorized)
        mockMvc.perform(get("/jobs/search").param("q", "kotlin")).andExpect(status().isUnauthorized)
    }
}
