package com.skill2career.application.job.exception

class TrackedCompanyNotFound(
    id: Long,
) : RuntimeException("no tracked company $id")
