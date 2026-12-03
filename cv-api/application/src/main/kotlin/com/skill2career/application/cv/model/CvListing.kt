package com.skill2career.application.cv.model

import com.skill2career.domain.job.model.ListedJob

data class CvListing(
    val summary: CvRequestSummary,
    val job: ListedJob?,
)
