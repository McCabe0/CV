package com.skill2career.domain.cv.model

import com.skill2career.domain.cv.model.CvFixtures.cv
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class CvTest {
    @Test
    fun `needs a summary and at least one skill`() {
        assertThatThrownBy { cv(summary = " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { cv(skills = emptyList()) }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
