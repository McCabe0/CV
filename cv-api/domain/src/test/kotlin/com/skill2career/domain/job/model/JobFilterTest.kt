package com.skill2career.domain.job.model

import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class JobFilterTest {
    @Test
    fun `with no filter, every job is kept`() {
        assertThat(JobFilter().accepts(posting(location = null, workplace = null))).isTrue()
    }

    @Test
    fun `remote only keeps the jobs whose board says they are remote`() {
        val remoteOnly = JobFilter(remoteOnly = true)

        assertThat(remoteOnly.accepts(posting(workplace = Workplace.REMOTE))).isTrue()
        assertThat(remoteOnly.accepts(posting(workplace = Workplace.HYBRID))).isFalse()
        assertThat(remoteOnly.accepts(posting(workplace = Workplace.ONSITE))).isFalse()
    }

    @Test
    fun `remote only leaves out a job whose board does not say where it is done`() {
        assertThat(JobFilter(remoteOnly = true).accepts(posting(workplace = null))).isFalse()
    }

    @Test
    fun `a location keeps the jobs whose location names it, whatever its case`() {
        val london = JobFilter(location = "london")

        assertThat(london.accepts(posting(location = "Cardiff, London or Remote (UK)"))).isTrue()
        assertThat(london.accepts(posting(location = "Dublin"))).isFalse()
        assertThat(london.accepts(posting(location = null))).isFalse()
    }

    @Test
    fun `a blank location is no filter`() {
        assertThat(JobFilter(location = "  ").accepts(posting(location = null))).isTrue()
    }

    @Test
    fun `remote only and a location together keep remote jobs in that place`() {
        val remoteInUk = JobFilter(remoteOnly = true, location = "UK")

        assertThat(remoteInUk.accepts(posting(location = "Remote (UK)", workplace = Workplace.REMOTE))).isTrue()
        assertThat(remoteInUk.accepts(posting(location = "Remote, Poland", workplace = Workplace.REMOTE))).isFalse()
        assertThat(remoteInUk.accepts(posting(location = "London, UK", workplace = Workplace.ONSITE))).isFalse()
    }
}
