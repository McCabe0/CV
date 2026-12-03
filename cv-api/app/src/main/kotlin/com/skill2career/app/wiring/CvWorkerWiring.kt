package com.skill2career.app.wiring

import com.skill2career.adapter.agents.CvGuide
import com.skill2career.adapter.agents.FileCvGuide
import com.skill2career.adapter.agents.LlmCritic
import com.skill2career.adapter.agents.LlmFitExplainer
import com.skill2career.adapter.agents.LlmInterviewer
import com.skill2career.adapter.agents.LlmWriter
import com.skill2career.adapter.llm.AgentLlms
import com.skill2career.adapter.llm.LlmClients
import com.skill2career.adapter.llm.LlmProperties
import com.skill2career.adapter.messaging.CvWorkListener
import com.skill2career.adapter.messaging.FitWorkListener
import com.skill2career.app.role.AppRole
import com.skill2career.app.role.ConditionalOnRole
import com.skill2career.application.cv.port.outbound.CriticPort
import com.skill2career.application.cv.port.outbound.CvRequestPort
import com.skill2career.application.cv.port.outbound.InterviewerPort
import com.skill2career.application.cv.port.outbound.WriterPort
import com.skill2career.application.cv.service.CvWritingService
import com.skill2career.application.job.port.outbound.FitExplainerPort
import com.skill2career.application.job.port.outbound.FitSummaryPort
import com.skill2career.application.job.port.outbound.JobPort
import com.skill2career.application.job.port.outbound.TrackedCompanyPort
import com.skill2career.application.job.service.FitSummaryWritingService
import com.skill2career.application.job.service.ListedJobFinder
import com.skill2career.application.profile.port.outbound.ProfilePort
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import

@Configuration(proxyBeanMethods = false)
@ConditionalOnRole(AppRole.CV_WORKER)
@EnableConfigurationProperties(LlmProperties::class)
@Import(CvWorkListener::class, FitWorkListener::class)
class CvWorkerWiring {
    @Bean
    fun llms(properties: LlmProperties): AgentLlms = LlmClients.forAgents(properties)

    @Bean
    fun interviewer(llms: AgentLlms): InterviewerPort = LlmInterviewer(llms.interviewer)

    @Bean
    fun writer(
        llms: AgentLlms,
        guide: CvGuide,
    ): WriterPort = LlmWriter(llms.writer, guide)

    @Bean
    fun critic(
        llms: AgentLlms,
        guide: CvGuide,
    ): CriticPort = LlmCritic(llms.critic, guide)

    /** The CV guide and examples, read once, from cv-guide/ in the image. */
    @Bean
    fun cvGuide(): CvGuide = FileCvGuide()

    @Bean
    fun cvWritingService(
        requests: CvRequestPort,
        profiles: ProfilePort,
        interviewer: InterviewerPort,
        writer: WriterPort,
        critic: CriticPort,
        jobs: JobPort,
        companies: TrackedCompanyPort,
    ): CvWritingService = CvWritingService(requests, profiles, interviewer, writer, critic, ListedJobFinder(jobs, companies))

    @Bean
    fun fitExplainer(llms: AgentLlms): FitExplainerPort = LlmFitExplainer(llms.default)

    @Bean
    fun fitSummaryWritingService(
        summaries: FitSummaryPort,
        profiles: ProfilePort,
        jobs: JobPort,
        companies: TrackedCompanyPort,
        explainer: FitExplainerPort,
    ): FitSummaryWritingService = FitSummaryWritingService(summaries, profiles, jobs, companies, explainer)
}
