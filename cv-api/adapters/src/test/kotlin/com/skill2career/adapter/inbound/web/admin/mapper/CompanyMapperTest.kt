package com.skill2career.adapter.inbound.web.admin.mapper

import com.skill2career.domain.job.model.SourceType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class CompanyMapperTest {
    @Test
    fun `takes and shows every board we read, by the same name`() {
        SourceType.entries.forEach { assertThat(CompanyMapper.toDomain(CompanyMapper.toDto(it))).isEqualTo(it) }
    }
}
