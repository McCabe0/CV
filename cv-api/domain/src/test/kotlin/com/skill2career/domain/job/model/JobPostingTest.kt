package com.skill2career.domain.job.model

import com.skill2career.domain.job.model.JobFixtures.posting
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class JobPostingTest {
    @Test
    fun `a posting needs an id, a title and a link to apply`() {
        assertThatThrownBy { posting(externalId = " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { posting(title = " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { posting(applyUrl = " ") }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
