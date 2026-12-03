package com.skill2career.adapter.web.job

import com.skill2career.adapter.web.security.ownerId
import com.skill2career.application.job.port.inbound.MatchJobsUseCase
import com.skill2career.application.job.port.inbound.SearchJobsUseCase
import com.skill2career.domain.job.model.JobFilter
import com.skill2career.domain.job.model.JobMatch
import com.skill2career.domain.job.model.JobPage
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * Live jobs from our copy of the boards, a page at a time: those that fit the signed in candidate's
 * profile, or those matching what they typed.
 */
@Tag(name = "jobs")
@RestController
@RequestMapping("/jobs")
@PreAuthorize("hasRole('CANDIDATE')")
class JobMatchResource(
    private val matchJobs: MatchJobsUseCase,
    private val searchJobs: SearchJobsUseCase,
) {
    @Operation(
        summary = "Jobs that fit your skills",
        description = "Best first, ${JobPage.SIZE} a page. 404 until you have saved a profile.",
    )
    @GetMapping("/matches")
    fun matches(
        @AuthenticationPrincipal jwt: Jwt,
        @Parameter(description = "Only jobs whose board says they are remote.")
        @RequestParam(defaultValue = "false") remoteOnly: Boolean,
        @Parameter(description = "Only jobs whose location names this, eg London or UK.")
        @RequestParam(required = false)
        @Size(max = 100) location: String?,
        @Parameter(description = "Which page, from 1.")
        @RequestParam(defaultValue = "1")
        @Min(1)
        @Max(JobPage.MAX_PAGE.toLong()) page: Int,
    ): JobPageResponse = JobPageResponse.of(matchJobs.match(jwt.ownerId(), JobFilter(remoteOnly, location), page))

    @Operation(
        summary = "Search every live job",
        description =
            "What you type, as a web search engine reads it: every word, unless you say or; a phrase in " +
                "quotes; a word to leave out after a minus. Best match first, ${JobPage.SIZE} a page. " +
                "No profile needed; with one, each job says which of your skills it asks for.",
    )
    @GetMapping("/search")
    fun search(
        @AuthenticationPrincipal jwt: Jwt,
        @Parameter(description = "What to search for, eg backend engineer.")
        @RequestParam
        @NotBlank
        @Size(max = 200) q: String,
        @Parameter(description = "Only jobs whose board says they are remote.")
        @RequestParam(defaultValue = "false") remoteOnly: Boolean,
        @Parameter(description = "Only jobs whose location names this, eg London or UK.")
        @RequestParam(required = false)
        @Size(max = 100) location: String?,
        @Parameter(description = "Which page, from 1.")
        @RequestParam(defaultValue = "1")
        @Min(1)
        @Max(JobPage.MAX_PAGE.toLong()) page: Int,
    ): JobPageResponse = JobPageResponse.of(searchJobs.search(jwt.ownerId(), q, JobFilter(remoteOnly, location), page))
}

/** One page of jobs, and how many there are on all the pages. */
data class JobPageResponse(
    val jobs: List<JobMatchResponse>,
    /** This page's number, from 1. */
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val totalPages: Int,
) {
    companion object {
        fun of(page: JobPage) =
            JobPageResponse(
                jobs = page.jobs.map(JobMatchResponse::of),
                page = page.page,
                pageSize = JobPage.SIZE,
                total = page.total,
                totalPages = page.totalPages,
            )
    }
}

data class JobMatchResponse(
    val id: Long,
    val title: String,
    val company: String,
    val location: String?,
    /** REMOTE, HYBRID or ONSITE; null when the board does not say. */
    val workplace: String?,
    /** The company's own page for the job. */
    val applyUrl: String,
    /** The candidate's skills the job asks for: maybe none, for a job they searched for. */
    val matchedSkills: List<String>,
    val firstSeenAt: Instant,
) {
    companion object {
        fun of(match: JobMatch): JobMatchResponse {
            val posting = match.job.posting
            return JobMatchResponse(
                id = match.job.id!!,
                title = posting.title,
                company = match.company,
                location = posting.location,
                workplace = posting.workplace?.name,
                applyUrl = posting.applyUrl,
                matchedSkills = match.matchedSkills,
                firstSeenAt = match.job.firstSeenAt,
            )
        }
    }
}
