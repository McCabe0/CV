package com.skill2career.adapter.common.messaging

/** The topics, as decisions/messaging.md lists them. */
object Topics {
    /** A CV request for the cv-worker to take as far as it can. Keyed by the request, so its messages stay in order. */
    const val CV_REQUESTED = "cv.requested"

    /** A CV request changed: every api instance passes it to the progress streams it holds. */
    const val CV_PROGRESS = "cv.progress"

    /** One company's board for a job-worker to crawl. Keyed by the company. */
    const val JOBS_CRAWL = "jobs.crawl"

    /** A candidate's summary of why a job fits them, for the cv-worker to write. Keyed by the summary. */
    const val JOBS_FIT = "jobs.fit"
}
