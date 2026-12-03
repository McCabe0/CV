package com.skill2career.application.cv.exception

class CvRequestNotFinished(
    id: Long,
) : RuntimeException("CV request $id is not finished yet")
