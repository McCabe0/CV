package com.skill2career.application.job.exception

class CompanyNotTracked(
    id: Long,
) : RuntimeException("company $id is no longer tracked")
