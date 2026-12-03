package com.skill2career.adapter.inbound.web.profile.dto.request

/** The checks the profile's requests share. */
internal object ProfileValidation {
    const val WEB_URL = "^https?://\\S+$"

    /** A year, or a year and month: `2021` or `2021-03`. Blank is taken as not given. */
    const val MONTH_OR_YEAR = "^(\\d{4}(-(0[1-9]|1[0-2]))?)?$"
    const val ENDS_AFTER_START = "the end date must not be before the start date"

    /**
     * Whether the end is not before the start, comparing only as far as both go, so `2021` does not end before
     * `2021-03`. Missing or badly formed dates are left to the other checks.
     */
    fun inOrder(
        start: String?,
        end: String?,
    ): Boolean {
        val format = Regex(MONTH_OR_YEAR)
        if (start.isNullOrBlank() || end.isNullOrBlank() || !format.matches(start) || !format.matches(end)) return true
        val length = minOf(start.length, end.length)
        return end.take(length) >= start.take(length)
    }
}
