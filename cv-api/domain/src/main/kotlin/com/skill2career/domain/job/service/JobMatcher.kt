package com.skill2career.domain.job.service

import com.skill2career.domain.job.model.JobMatch
import com.skill2career.domain.job.model.JobPosting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Skills

object JobMatcher {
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
