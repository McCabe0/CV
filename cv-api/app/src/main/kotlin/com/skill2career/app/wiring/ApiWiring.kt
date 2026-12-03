package com.skill2career.app.wiring

import com.skill2career.adapter.messaging.CvProgressListener
import com.skill2career.adapter.persistence.job.PostgresJobIndex
import com.skill2career.adapter.web.ApiExceptionHandler
import com.skill2career.adapter.web.admin.CompanyAdminResource
import com.skill2career.adapter.web.cv.CvRequestResource
import com.skill2career.adapter.web.cv.ProgressStreams
import com.skill2career.adapter.web.job.JobFitResource
import com.skill2career.adapter.web.job.JobMatchResource
import com.skill2career.adapter.web.profile.ProfileResource
import com.skill2career.app.role.AppRole
import com.skill2career.app.role.ConditionalOnRole
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.cv.service.CvRequestService
import com.skill2career.application.job.port.outbound.CrawlQueuePort
import com.skill2career.application.job.port.outbound.CrawlResultPort
import com.skill2career.application.job.port.outbound.FitSummaryPort
import com.skill2career.application.job.port.outbound.JobBoardPort
import com.skill2career.application.job.port.outbound.JobIndexPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.job.service.CompanyAdminService
import com.skill2career.application.job.service.FitSummaryService
import com.skill2career.application.job.service.JobMatchService
import com.skill2career.application.job.service.ListedJobFinder
import com.skill2career.application.profile.port.outbound.ProfilePort
import com.skill2career.application.profile.service.ProfileService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import java.time.Clock

/**
 * The http api. Only the `api` role serves it. The use cases are plain kotlin, made beans here. Each
 * instance holds the progress streams of the candidates connected to it, fed from kafka.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnRole(AppRole.API)
@Import(
    ProfileResource::class,
    CvRequestResource::class,
    ProgressStreams::class,
    CvProgressListener::class,
    JobMatchResource::class,
    JobFitResource::class,
    PostgresJobIndex::class,
    CompanyAdminResource::class,
    JobBoardWiring::class,
    ApiExceptionHandler::class,
)
class ApiWiring {
    @Bean
    fun companyAdminService(
        companies: TrackedCompanyPort,
        jobs: JobPort,
        results: CrawlResultPort,
        boards: List<JobBoardPort>,
        queue: CrawlQueuePort,
        clock: Clock,
    ): CompanyAdminService = CompanyAdminService(companies, jobs, results, boards, queue, clock)

    @Bean
    fun profileService(profiles: ProfilePort): ProfileService = ProfileService(profiles)

    @Bean
    fun cvRequestService(
        requests: CvRequestPort,
        profiles: ProfilePort,
        jobs: JobPort,
        companies: TrackedCompanyPort,
    ): CvRequestService = CvRequestService(requests, profiles, jobs, ListedJobFinder(jobs, companies))

    @Bean
    fun jobMatchService(
        profiles: ProfilePort,
        index: JobIndexPort,
    ): JobMatchService = JobMatchService(profiles, index)

    @Bean
    fun fitSummaryService(
        profiles: ProfilePort,
        jobs: JobPort,
        summaries: FitSummaryPort,
    ): FitSummaryService = FitSummaryService(profiles, jobs, summaries)
}
