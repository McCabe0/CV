package com.skill2career.adapter.inbound.web.job

import com.skill2career.adapter.inbound.web.common.security.ownerId
import com.skill2career.adapter.inbound.web.job.dto.response.JobPageResponse
import com.skill2career.adapter.inbound.web.job.mapper.JobMatchMapper
import com.skill2career.application.job.port.inbound.MatchJobsUseCase
import com.skill2career.application.job.port.inbound.SearchJobsUseCase
import com.skill2career.domain.job.model.JobFilter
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

/** Live jobs from our copy of the boards that fit the signed in candidate's profile, a page at a time. */
@Tag(name = "jobs")
@RestController
@RequestMapping("/jobs")
@PreAuthorize("hasRole('CANDIDATE')")
class JobMatchController(
    private val matchJobs: MatchJobsUseCase,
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
    ): JobPageResponse = JobMatchMapper.toResponse(matchJobs.match(jwt.ownerId(), JobFilter(remoteOnly, location), page))
}
