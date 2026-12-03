package com.skill2career.application.job.port.outbound

import java.time.LocalDate

class FakeCrawlRunPort : CrawlRunPort {
    private val claimed = mutableSetOf<LocalDate>()

    override fun claim(day: LocalDate): Boolean = claimed.add(day)
}
