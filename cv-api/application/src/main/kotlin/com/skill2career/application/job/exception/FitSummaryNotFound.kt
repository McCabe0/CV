package com.skill2career.application.job.exception

class FitSummaryNotFound(
    what: String,
) : RuntimeException("no summary $what")
