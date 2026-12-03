package com.skill2career.application.job.exception

import com.skill2career.domain.job.model.SourceType

class CompanyAlreadyTracked(
    source: SourceType,
    boardToken: String,
) : RuntimeException("the $source board '$boardToken' is already tracked")
