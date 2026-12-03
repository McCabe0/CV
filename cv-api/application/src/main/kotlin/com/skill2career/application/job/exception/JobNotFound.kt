package com.skill2career.application.job.exception

class JobNotFound(
    id: Long,
) : RuntimeException("no job $id")
