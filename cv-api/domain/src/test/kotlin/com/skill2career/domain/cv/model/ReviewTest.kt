package com.skill2career.domain.cv.model

import com.skill2career.domain.cv.model.CvFixtures.review
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class ReviewTest {
    @Test
    fun `a score is out of 100`() {
        assertThatThrownBy { review(score = 101) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { review(score = -1) }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `a review is approved when the critic approves it`() {
        assertThat(review(approved = true).approved).isTrue()
        assertThat(review(approved = false).approved).isFalse()
    }

    @Test
    fun `a draft with an invented fact is never approved, whatever the critic says`() {
        val review = review(approved = true, issues = listOf(Issue(IssueKind.INVENTED_FACT, "No such employer")))

        assertThat(review.approved).isFalse()
    }
}
