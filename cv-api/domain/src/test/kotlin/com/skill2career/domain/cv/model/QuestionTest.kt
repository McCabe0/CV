package com.skill2career.domain.cv.model

import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class QuestionTest {
    @Test
    fun `a question needs words, and an id to answer it by`() {
        assertThatThrownBy { Question(1, " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { Question(0, "Why?") }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
