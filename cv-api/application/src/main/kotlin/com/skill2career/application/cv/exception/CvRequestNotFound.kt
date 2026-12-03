package com.skill2career.application.cv.exception

class CvRequestNotFound(
    id: Long,
) : RuntimeException("no CV request $id")
