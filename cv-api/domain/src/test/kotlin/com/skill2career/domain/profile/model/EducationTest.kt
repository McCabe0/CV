package com.skill2career.domain.profile.model

import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class EducationTest {
    @Test
    fun `a qualification needs its name and where it was studied`() {
        assertThatThrownBy { Education(qualification = " ", institution = "Leeds") }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { Education(qualification = "BSc", institution = " ") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }
}
