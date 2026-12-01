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
import com.skill2career.application.cv.AnswerQuestions
import com.skill2career.application.cv.CvRequestStore
import com.skill2career.application.cv.DeleteCvRequest
import com.skill2career.application.cv.FindCvRequest
import com.skill2career.application.cv.ListCvRequests
import com.skill2career.application.cv.RequestCv
import com.skill2career.application.job.CrawlNow
import com.skill2career.application.job.CrawlQueue
import com.skill2career.application.job.CrawlResults
import com.skill2career.application.job.FindFitSummary
import com.skill2career.application.job.FitSummaryStore
import com.skill2career.application.job.JobIndex
import com.skill2career.application.job.JobSource
import com.skill2career.application.job.JobStore
import com.skill2career.application.job.ListCompanies
import com.skill2career.application.job.ListedJobs
import com.skill2career.application.job.MatchJobs
import com.skill2career.application.job.RequestFitSummary
import com.skill2career.application.job.SearchJobs
import com.skill2career.application.job.StopTracking
import com.skill2career.application.job.TrackCompany
import com.skill2career.application.job.TrackedCompanyStore
import com.skill2career.application.profile.FindProfile
import com.skill2career.application.profile.ProfileStore
import com.skill2career.application.profile.SaveProfile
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
    fun listCompanies(
        companies: TrackedCompanyStore,
        jobs: JobStore,
        results: CrawlResults,
    ): ListCompanies = ListCompanies(companies, jobs, results)

    @Bean
    fun trackCompany(
        companies: TrackedCompanyStore,
        sources: List<JobSource>,
        queue: CrawlQueue,
    ): TrackCompany = TrackCompany(companies, sources, queue)

    @Bean
    fun stopTracking(
        companies: TrackedCompanyStore,
        jobs: JobStore,
        clock: Clock,
    ): StopTracking = StopTracking(companies, jobs, clock)

    @Bean
    fun crawlNow(
        companies: TrackedCompanyStore,
        queue: CrawlQueue,
    ): CrawlNow = CrawlNow(companies, queue)

    @Bean
    fun saveProfile(store: ProfileStore): SaveProfile = SaveProfile(store)

    @Bean
    fun findProfile(store: ProfileStore): FindProfile = FindProfile(store)

    @Bean
    fun requestCv(
        profiles: ProfileStore,
        requests: CvRequestStore,
        jobs: JobStore,
    ): RequestCv = RequestCv(profiles, requests, jobs)

    @Bean
    fun findCvRequest(requests: CvRequestStore): FindCvRequest = FindCvRequest(requests)

    @Bean
    fun listCvRequests(
        requests: CvRequestStore,
        jobs: JobStore,
        companies: TrackedCompanyStore,
    ): ListCvRequests = ListCvRequests(requests, ListedJobs(jobs, companies))

    @Bean
    fun deleteCvRequest(requests: CvRequestStore): DeleteCvRequest = DeleteCvRequest(requests)

    @Bean
    fun answerQuestions(
        requests: CvRequestStore,
        profiles: ProfileStore,
    ): AnswerQuestions = AnswerQuestions(requests, profiles)

    @Bean
    fun matchJobs(
        profiles: ProfileStore,
        index: JobIndex,
    ): MatchJobs = MatchJobs(profiles, index)

    @Bean
    fun searchJobs(
        profiles: ProfileStore,
        index: JobIndex,
    ): SearchJobs = SearchJobs(profiles, index)

    @Bean
    fun requestFitSummary(
        profiles: ProfileStore,
        jobs: JobStore,
        summaries: FitSummaryStore,
    ): RequestFitSummary = RequestFitSummary(profiles, jobs, summaries)

    @Bean
    fun findFitSummary(summaries: FitSummaryStore): FindFitSummary = FindFitSummary(summaries)
}
