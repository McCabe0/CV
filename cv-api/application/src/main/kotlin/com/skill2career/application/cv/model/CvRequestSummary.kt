package com.skill2career.application.cv.model

import com.skill2career.domain.cv.model.CvStatus
import java.time.Instant

data class CvRequestSummary(
    val id: Long,
    val status: CvStatus,
    val jobId: Long?,
    val createdAt: Instant,
)
