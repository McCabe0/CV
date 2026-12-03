package com.skill2career.domain.job.model

import com.skill2career.domain.job.model.JobFixtures.COMPANY
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import java.time.Instant
import kotlin.test.Test

class TrackedCompanyTest {
    private val now = Instant.parse("2026-11-23T06:00:00Z")

    @Test
    fun `a tracked company needs a name and a board token`() {
        assertThatThrownBy { COMPANY.copy(name = " ") }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { COMPANY.copy(boardToken = " ") }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `a company is tracked until an admin stops tracking it, and can be tracked again`() {
        assertThat(COMPANY.tracked).isTrue()

        val untracked = COMPANY.untracked(now)

        assertThat(untracked.tracked).isFalse()
        assertThat(untracked.untrackedAt).isEqualTo(now)
        assertThat(untracked.trackedAgain(name = "Monzo Bank").tracked).isTrue()
        assertThat(untracked.trackedAgain(name = "Monzo Bank").name).isEqualTo("Monzo Bank")
    }
}
