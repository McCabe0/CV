package com.skill2career.app.wiring

import com.skill2career.adapter.inbound.messaging.CvProgressListener
import com.skill2career.adapter.inbound.web.admin.CompanyAdminController
import com.skill2career.adapter.inbound.web.common.ApiExceptionHandler
import com.skill2career.adapter.inbound.web.cv.CvRequestController
import com.skill2career.adapter.inbound.web.cv.CvRequestExceptionHandler
import com.skill2career.adapter.inbound.web.cv.ProgressStreams
import com.skill2career.adapter.inbound.web.job.JobFitController
import com.skill2career.adapter.inbound.web.job.JobMatchController
import com.skill2career.adapter.inbound.web.job.JobSearchController
import com.skill2career.adapter.inbound.web.profile.ProfileController
import com.skill2career.adapter.inbound.web.profile.ProfileExceptionHandler
import com.skill2career.adapter.outbound.persistence.job.JobIndexPersistenceAdapter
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
import com.skill2career.application.job.port.outbound.ListedJobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.job.service.CompanyAdminService
import com.skill2career.application.job.service.FitSummaryService
import com.skill2career.application.job.service.JobMatchService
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
    ProfileController::class,
    ProfileExceptionHandler::class,
    CvRequestController::class,
    CvRequestExceptionHandler::class,
    ProgressStreams::class,
    CvProgressListener::class,
    JobMatchController::class,
    JobSearchController::class,
    JobFitController::class,
    JobIndexPersistenceAdapter::class,
    CompanyAdminController::class,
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
        listedJobs: ListedJobPort,
    ): CvRequestService = CvRequestService(requests, profiles, jobs, listedJobs)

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
