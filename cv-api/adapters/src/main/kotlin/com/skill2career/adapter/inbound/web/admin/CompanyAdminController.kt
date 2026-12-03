package com.skill2career.adapter.inbound.web.admin

import com.skill2career.adapter.inbound.web.admin.dto.SourceTypeDto
import com.skill2career.adapter.inbound.web.admin.dto.request.TrackCompanyRequest
import com.skill2career.adapter.inbound.web.admin.dto.response.CompanyResponse
import com.skill2career.adapter.inbound.web.admin.mapper.CompanyMapper
import com.skill2career.adapter.outbound.jobboard.exception.UnknownJobBoard
import com.skill2career.application.job.model.CompanyHealth
import com.skill2career.application.job.port.inbound.CrawlNowUseCase
import com.skill2career.application.job.port.inbound.ListCompaniesUseCase
import com.skill2career.application.job.port.inbound.StopTrackingUseCase
import com.skill2career.application.job.port.inbound.TrackCompanyUseCase
import com.skill2career.domain.job.model.SourceType
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.ErrorResponseException
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.net.URI

/**
 * The tracked companies and their crawls, for admins only. Adding a company saves it and queues its crawl,
 * and stopping one closes its jobs and saves it, each in one transaction. See decisions/jobs.md.
 */
@Tag(name = "admin")
@RestController
@RequestMapping("/admin/companies")
@PreAuthorize("hasRole('ADMIN')")
class CompanyAdminController(
    private val list: ListCompaniesUseCase,
    private val track: TrackCompanyUseCase,
    private val stop: StopTrackingUseCase,
    private val crawlNow: CrawlNowUseCase,
) {
    @Operation(summary = "Every company, with its live jobs and last crawl", description = "Tracked companies first.")
    @GetMapping
    fun list(): List<CompanyResponse> = list.list().map(CompanyMapper::toResponse)

    @Operation(
        summary = "Track a company's job board",
        description =
            "The board is read once first: 422 when it does not exist, 502 when it could not be read just " +
                "now. Its first crawl is queued at once. A board tracked before is tracked again.",
    )
    @PostMapping
    @Transactional
    fun track(
        @Valid @RequestBody body: TrackCompanyRequest,
    ): ResponseEntity<CompanyResponse> {
        val name = body.name.trim()
        val token = body.boardToken.trim()
        val company =
            try {
                track.track(name, CompanyMapper.toDomain(body.source), token)
            } catch (unknown: UnknownJobBoard) {
                throw noSuchBoard(body.source, token, unknown)
            }
        return ResponseEntity
            .created(
                URI.create("/admin/companies/${company.id}"),
            ).body(CompanyMapper.toResponse(company))
    }

    @Operation(summary = "Stop tracking a company", description = "It is kept, but no longer crawled, and its live jobs close.")
    @DeleteMapping("/{id}")
    @Transactional
    fun stop(
        @PathVariable id: Long,
    ): CompanyResponse = CompanyMapper.toResponse(stop.stop(id))

    @Operation(summary = "Crawl a company now", description = "409 when it is no longer tracked.")
    @PostMapping("/{id}/crawl")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun crawl(
        @PathVariable id: Long,
    ) = crawlNow.crawl(id)

    private fun noSuchBoard(
        source: SourceTypeDto,
        token: String,
        cause: UnknownJobBoard,
    ) = ErrorResponseException(
        HttpStatus.UNPROCESSABLE_CONTENT,
        ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "There is no $source board called '$token'. Check the board token.",
        ),
        cause,
    )
}
