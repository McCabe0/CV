package com.skill2career.domain.job.model

/**
 * What a candidate narrows their matches to. Remote only keeps just the jobs whose board says they are
 * remote, so a job whose board does not say is left out. A location keeps the jobs whose location names it.
 */
data class JobFilter(
    val remoteOnly: Boolean = false,
    val location: String? = null,
) {
    /** The location asked for, or null when none was. */
    val place: String? get() = location?.trim()?.ifEmpty { null }

    fun accepts(posting: JobPosting): Boolean {
        if (remoteOnly && posting.workplace != Workplace.REMOTE) return false
        val place = place ?: return true
        return posting.location?.contains(place, ignoreCase = true) == true
    }
}
