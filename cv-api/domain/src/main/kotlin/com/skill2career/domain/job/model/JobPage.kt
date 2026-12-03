package com.skill2career.domain.job.model

/** One page of jobs, numbered from 1, and how many there are on all the pages together. */
data class JobPage(
    val jobs: List<JobMatch>,
    val page: Int,
    val total: Int,
) {
    val totalPages: Int get() = (total + SIZE - 1) / SIZE

    companion object {
        /** Jobs on a page. */
        const val SIZE = 10

        /** The furthest page that can be asked for, so a page's start is always a small number. */
        const val MAX_PAGE = 1000

        /** How many jobs come before [page]. */
        fun offset(page: Int): Int {
            require(page in 1..MAX_PAGE) { "a page is from 1 to $MAX_PAGE" }
            return (page - 1) * SIZE
        }

        /** The [page] of [all]: empty past the last page. */
        fun of(
            all: List<JobMatch>,
            page: Int,
        ): JobPage = JobPage(all.drop(offset(page)).take(SIZE), page, all.size)
    }
}
