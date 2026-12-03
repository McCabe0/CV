package com.skill2career.application.job.port.outbound

import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.TrackedCompany

class FakeTrackedCompanyPort(
    vararg companies: TrackedCompany,
) : TrackedCompanyPort {
    private val companies = companies.associateBy { it.id!! }.toMutableMap()
    private var nextId = (this.companies.keys.maxOrNull() ?: 0) + 1

    override fun all(): List<TrackedCompany> = companies.values.sortedBy { it.id }

    override fun find(id: Long): TrackedCompany? = companies[id]

    override fun findByBoard(
        source: SourceType,
        boardToken: String,
    ): TrackedCompany? = companies.values.find { it.source == source && it.boardToken == boardToken }

    override fun save(company: TrackedCompany): TrackedCompany {
        val saved = if (company.id == null) company.copy(id = nextId++) else company
        companies[saved.id!!] = saved
        return saved
    }
}
