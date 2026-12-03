package com.skill2career.domain.job.model

/**
 * How a crawl of one board went. A failed crawl is tried again later that day; a parked one failed every
 * try, and waits for the next day's crawl.
 */
enum class CrawlOutcome { WORKED, FAILED, PARKED }
