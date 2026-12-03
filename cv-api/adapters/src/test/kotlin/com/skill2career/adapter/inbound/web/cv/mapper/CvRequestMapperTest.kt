package com.skill2career.adapter.inbound.web.cv.mapper

import com.skill2career.domain.cv.model.CvStatus
import com.skill2career.domain.cv.model.IssueKind
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CvRequestMapperTest {
    @Test
    fun `shows every status a CV request can be in, by the same name`() {
        CvStatus.entries.forEach { assertThat(CvRequestMapper.toDto(it).name).isEqualTo(it.name) }
    }

    @Test
    fun `shows every kind of issue the critic can find, by the same name`() {
        IssueKind.entries.forEach { assertThat(CvRequestMapper.toDto(it).name).isEqualTo(it.name) }
    }
}
