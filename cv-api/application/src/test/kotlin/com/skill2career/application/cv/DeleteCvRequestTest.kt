package com.skill2career.application.cv

import com.skill2career.domain.cv.model.CvFixtures.cv
import com.skill2career.domain.cv.model.CvFixtures.review
import com.skill2career.domain.cv.model.CvFixtures.writing
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.OWNER
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class DeleteCvRequestTest {
    private val requests = InMemoryCvRequestStore()
    private val delete = DeleteCvRequest(requests)

    @Test
    fun `deletes a completed CV request for good`() {
        val completed = requests.save(writing().copy(id = null).withRound(Round(1, cv(), review())).completed())

        delete.delete(OWNER, completed.id!!)

        assertThat(requests.find(completed.id!!)).isNull()
    }

    @Test
    fun `refuses one still being written, keeping it`() {
        val writing = requests.save(writing().copy(id = null))
        assertThatThrownBy { delete.delete(OWNER, writing.id!!) }.isInstanceOf(CvRequestNotFinished::class.java)
        assertThat(requests.find(writing.id!!)).isNotNull()
    }

    @Test
    fun `will not delete another candidate's, nor say it is there`() {
        val theirs = requests.save(writing().copy(id = null, ownerId = OwnerId("someone-else")).failed("gave up"))

        assertThatThrownBy { delete.delete(OWNER, theirs.id!!) }.isInstanceOf(CvRequestNotFound::class.java)
        assertThat(requests.find(theirs.id!!)).isNotNull()
    }
}
