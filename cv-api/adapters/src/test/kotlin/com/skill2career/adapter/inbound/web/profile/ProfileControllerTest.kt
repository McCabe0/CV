package com.skill2career.adapter.inbound.web.profile

import com.skill2career.adapter.inbound.web.common.ApiExceptionHandler
import com.skill2career.adapter.inbound.web.common.security.SecurityConfiguration
import com.skill2career.adapter.inbound.web.profile.dto.request.EducationRequest
import com.skill2career.adapter.inbound.web.profile.dto.request.ProfileRequest
import com.skill2career.adapter.inbound.web.profile.dto.request.ProfileRequestFixtures
import com.skill2career.application.profile.exception.ProfileNotFound
import com.skill2career.application.profile.port.inbound.FindProfileUseCase
import com.skill2career.application.profile.port.inbound.SaveProfileUseCase
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import tools.jackson.databind.ObjectMapper
import kotlin.test.Test

@WebMvcTest(ProfileController::class)
@Import(SecurityConfiguration::class, ApiExceptionHandler::class, ProfileExceptionHandler::class)
class ProfileControllerTest {
    companion object {
        const val SUB = "candidate-sub"

        @JvmStatic
        fun invalidRequests(): List<ProfileRequest> =
            listOf(
                ProfileRequestFixtures.request(name = ""),
                ProfileRequestFixtures.request(name = "x".repeat(101)),
                ProfileRequestFixtures.request(skills = emptyList()),
                ProfileRequestFixtures.request(skills = listOf("")),
                ProfileRequestFixtures.request(skills = List(51) { "skill $it" }),
                ProfileRequestFixtures.request(experience = "", workHistory = emptyList()),
                ProfileRequestFixtures.request(education = ""),
                ProfileRequestFixtures.request(educationHistory = listOf(EducationRequest(qualification = "", institution = "Leeds"))),
                ProfileRequestFixtures.request(experience = "x".repeat(5001)),
                ProfileRequestFixtures.request(email = "not-an-email"),
                ProfileRequestFixtures.request(linkedin = "javascript:alert(1)"),
                ProfileRequestFixtures.request(workHistory = listOf(ProfileRequestFixtures.work(company = ""))),
                // Dates are a year, or a year and month, and end no earlier than they start.
                ProfileRequestFixtures.request(workHistory = listOf(ProfileRequestFixtures.work().copy(startDate = "March 2021"))),
                ProfileRequestFixtures.request(workHistory = listOf(ProfileRequestFixtures.work().copy(endDate = "2021-13"))),
                ProfileRequestFixtures.request(
                    workHistory = listOf(ProfileRequestFixtures.work().copy(startDate = "2021-03", endDate = "2021-02")),
                ),
                ProfileRequestFixtures.request(
                    educationHistory =
                        listOf(EducationRequest(qualification = "BA", institution = "Leeds", startDate = "2020", endDate = "2016")),
                ),
            )
    }

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var saveProfile: SaveProfileUseCase

    @MockitoBean
    lateinit var findProfile: FindProfileUseCase

    @MockitoBean
    lateinit var jwtDecoder: JwtDecoder

    private fun candidate() = jwt().jwt { it.subject(SUB) }.authorities(SimpleGrantedAuthority("ROLE_CANDIDATE"))

    private fun putProfile(body: Any) =
        put("/profile")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(body))

    @Test
    fun `saves the signed in user's profile, as theirs`() {
        whenever(saveProfile.save(any())).thenAnswer { (it.arguments[0] as Profile).copy(id = 7) }

        mockMvc
            .perform(putProfile(ProfileRequestFixtures.request()).with(candidate()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.name").value("Casey Candidate"))
            .andExpect(jsonPath("$.workHistory[0].company").value("Acme Payments"))

        val saved = argumentCaptor<Profile>().apply { verify(saveProfile).save(capture()) }.firstValue
        assertThat(saved.ownerId).isEqualTo(OwnerId(SUB))
    }

    @Test
    fun `saves jobs and qualifications, with no summary or education text needed`() {
        whenever(saveProfile.save(any())).thenAnswer { (it.arguments[0] as Profile).copy(id = 7) }
        val request =
            ProfileRequestFixtures.request(
                experience = " ",
                education = null,
                workHistory = listOf(ProfileRequestFixtures.work().copy(location = "Dublin")),
                educationHistory =
                    listOf(
                        EducationRequest(
                            qualification = "BSc Computer Science",
                            institution = "University of Leeds",
                            endDate = "2017",
                            grade = "First",
                        ),
                    ),
            )

        mockMvc
            .perform(putProfile(request).with(candidate()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.workHistory[0].location").value("Dublin"))
            .andExpect(jsonPath("$.educationHistory[0].institution").value("University of Leeds"))
            .andExpect(jsonPath("$.educationHistory[0].grade").value("First"))

        val saved = argumentCaptor<Profile>().apply { verify(saveProfile).save(capture()) }.firstValue
        assertThat(saved.experience).isNull()
        assertThat(saved.educationHistory.single().startDate).isNull()
    }

    @Test
    fun `takes an end in the same year as a start with a month, as only the year is known`() {
        whenever(saveProfile.save(any())).thenAnswer { (it.arguments[0] as Profile).copy(id = 7) }
        val request =
            ProfileRequestFixtures.request(
                workHistory = listOf(ProfileRequestFixtures.work().copy(startDate = "2021-03", endDate = "2021")),
            )

        mockMvc.perform(putProfile(request).with(candidate())).andExpect(status().isOk)
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    fun `refuses an invalid profile`(request: ProfileRequest) {
        mockMvc
            .perform(putProfile(request).with(candidate()))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(saveProfile)
    }

    @Test
    fun `returns the signed in user's profile`() {
        whenever(findProfile.find(OwnerId(SUB))).thenReturn(profile(id = 7, ownerId = OwnerId(SUB)))

        mockMvc
            .perform(get("/profile").with(candidate()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.skills[0]").value("Kotlin"))
            .andExpect(jsonPath("$.email").value("casey@example.com"))
    }

    @Test
    fun `says not found when the user has no profile yet`() {
        whenever(findProfile.find(OwnerId(SUB))).thenThrow(ProfileNotFound(OwnerId(SUB)))

        mockMvc
            .perform(get("/profile").with(candidate()))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `refuses a user who is not a candidate`() {
        mockMvc
            .perform(get("/profile").with(jwt().jwt { it.subject(SUB) }))
            .andExpect(status().isForbidden)
    }

    @Test
    fun `refuses a token with no subject, as it names no owner`() {
        mockMvc
            .perform(
                get("/profile").with(
                    jwt()
                        .jwt {
                            it.claims { c ->
                                c.remove("sub")
                            }
                        }.authorities(SimpleGrantedAuthority("ROLE_CANDIDATE")),
                ),
            ).andExpect(status().isForbidden)

        verifyNoInteractions(findProfile)
    }

    @Test
    fun `refuses a request with no token`() {
        mockMvc.perform(get("/profile")).andExpect(status().isUnauthorized)
    }
}
