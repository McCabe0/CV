package com.skill2career.domain.cv.model

import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class AnswerTest {
    @Test
    fun `an answer with no words is a skip`() {
        assertThat(Answer(1, null).skipped).isTrue()
        assertThat(Answer(1, "  ").skipped).isTrue()
        assertThat(Answer(1, "By 40%").skipped).isFalse()
    }
}
