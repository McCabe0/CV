package com.skill2career.application.job.port.outbound

import java.time.LocalDate

/** Which days' crawls have been queued, so each day's is queued once, by whichever job-worker asks first. */
interface CrawlRunPort {
    /** True for the one caller that claims [day]; false for every later one. */
    fun claim(day: LocalDate): Boolean
}
