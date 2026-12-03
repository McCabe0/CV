package com.skill2career.domain.profile.model

import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class FactTest {
    @Test
    fun `a fact needs a question and an answer`() {
        assertThatThrownBy { Fact(" ", "Yes") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { Fact("Why?", " ") }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
