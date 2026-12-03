package com.skill2career.adapter.inbound.web.profile.dto.request

import com.skill2career.adapter.inbound.web.profile.mapper.ProfileMapper
import com.skill2career.domain.profile.model.OwnerId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test

class ProfileRequestTest {
    @ParameterizedTest(name = "{0} to {1}: {2}")
    @CsvSource(
        nullValues = ["null"],
        value = [
            "2021-03, 2023,    true",
            "2021-03, 2021-03, true",
            // Only the year of the end is known, so it is not before March.
            "2021-03, 2021,    true",
            "2021,    2021-01, true",
            "2021-03, 2021-02, false",
            "2021,    2020-12, false",
            // A missing or badly formed date is left to the other checks.
            "null,    2020,    true",
            "2021,    null,    true",
            "'',      2020,    true",
            "2021,    '',      true",
            "March,   2020,    true",
            "2021,    May,     true",
        ],
    )
    fun `checks that a job and a qualification end no earlier than they start`(
        start: String?,
        end: String?,
        inOrder: Boolean,
    ) {
        val job = ProfileRequestFixtures.work().copy(startDate = start, endDate = end)
        val study = EducationRequest(qualification = "BSc", institution = "Leeds", startDate = start, endDate = end)

        assertThat(job.datesInOrder).isEqualTo(inOrder)
        assertThat(study.datesInOrder).isEqualTo(inOrder)
    }

    @Test
    fun `takes a blank optional detail of a job or qualification as not given`() {
        val request =
            ProfileRequestFixtures.request(
                workHistory = listOf(ProfileRequestFixtures.work().copy(startDate = "", endDate = " ", location = "")),
                educationHistory =
                    listOf(
                        EducationRequest(
                            qualification = "BSc",
                            institution = "Leeds",
                            startDate = "",
                            endDate = "",
                            grade = " ",
                            details = "",
                        ),
                    ),
            )

        val profile = ProfileMapper.toDomain(request, OwnerId("sub"))

        with(profile.workHistory.single()) {
            assertThat(listOf(startDate, endDate, location)).containsOnlyNulls()
        }
        with(profile.educationHistory.single()) {
            assertThat(listOf(startDate, endDate, grade, details)).containsOnlyNulls()
        }
    }
}
