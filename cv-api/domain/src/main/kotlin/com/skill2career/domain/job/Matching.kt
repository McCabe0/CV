package com.skill2career.domain.job

import com.skill2career.domain.profile.Skills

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

/** A job, with the name of the company that lists it. */
data class ListedJob(
    val job: Job,
    val company: String,
)

/** A job that fits a candidate, and which of their skills it asks for, in their spelling. */
data class JobMatch(
    val job: Job,
    val company: String,
    val matchedSkills: List<String>,
)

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

object Matching {
    /**
     * Whether [text] mentions [skill]: whatever its case, and as a whole word, so Java is not found in
     * JavaScript, while C#, C++ and .NET still are.
     */
    fun mentions(
        text: String,
        skill: String,
    ): Boolean = wholeWord(skill).containsMatchIn(text)

    /**
     * The [candidates] that ask for at least one of the [skills], best first: those asking for the most
     * skills, then those naming more of them in their title, then the newest. Inactive jobs never match.
     */
    fun rank(
        skills: Skills,
        candidates: List<ListedJob>,
    ): List<JobMatch> {
        val patterns = skills.associateWith(::wholeWord)
        return candidates
            .filter { it.job.active }
            .map { listed ->
                val matched = matched(patterns, listed.job.posting)
                val inTitle = matched.values.count { it.containsMatchIn(listed.job.posting.title) }
                Ranked(JobMatch(listed.job, listed.company, matched.keys.toList()), inTitle)
            }.filter { it.match.matchedSkills.isNotEmpty() }
            .sortedWith(
                compareByDescending<Ranked> { it.match.matchedSkills.size }
                    .thenByDescending { it.inTitle }
                    .thenByDescending { it.match.job.firstSeenAt }
                    .thenBy { it.match.job.id },
            ).map { it.match }
    }

    /** A job the candidate found themselves, with which of their [skills] it asks for: maybe none. */
    fun matchOf(
        skills: List<String>,
        listed: ListedJob,
    ): JobMatch {
        val matched = matched(skills.associateWith(::wholeWord), listed.job.posting)
        return JobMatch(listed.job, listed.company, matched.keys.toList())
    }

    /** The skills, of [patterns], that the posting's title or description mentions. */
    private fun matched(
        patterns: Map<String, Regex>,
        posting: JobPosting,
    ): Map<String, Regex> {
        val text = posting.title + "\n" + posting.description
        return patterns.filterValues { it.containsMatchIn(text) }
    }

    private class Ranked(
        val match: JobMatch,
        val inTitle: Int,
    )

    /** Not next to another letter or digit, so a skill's own symbols, like the + in C++, still count. */
    private fun wholeWord(skill: String) =
        Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(skill.trim()) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
}
