package com.skill2career.application.job.port.inbound

import com.skill2career.application.job.model.CompanyHealth

/** Every company, tracked or not, with its health: the tracked ones first, each group by name. */
interface ListCompaniesUseCase {
    fun list(): List<CompanyHealth>
}
