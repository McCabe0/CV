package com.skill2career.app.wiring

import com.skill2career.adapter.common.messaging.Topics
import com.skill2career.adapter.inbound.web.common.security.SecurityConfiguration
import com.skill2career.adapter.outbound.messaging.outbox.OutboxRelay
import com.skill2career.adapter.outbound.messaging.outbox.OutboxWriter
import com.skill2career.adapter.outbound.persistence.cv.CvRequestPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.CrawlResultPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.FitSummaryPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.JobPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.ListedJobPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.job.TrackedCompanyPersistenceAdapter
import com.skill2career.adapter.outbound.persistence.profile.ProfilePersistenceAdapter
import org.apache.kafka.clients.admin.NewTopic
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.kafka.config.TopicBuilder
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.annotation.Scheduled

/**
 * What every role needs: the database and its outbox, kafka's topics, and security, as every role
 * serves its health checks. The api and the cv-worker both write the outbox, so every role relays it.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EntityScan("com.skill2career.adapter")
@EnableJpaRepositories("com.skill2career.adapter")
@Import(
    SecurityConfiguration::class,
    ProfilePersistenceAdapter::class,
    CvRequestPersistenceAdapter::class,
    TrackedCompanyPersistenceAdapter::class,
    JobPersistenceAdapter::class,
    CrawlResultPersistenceAdapter::class,
    FitSummaryPersistenceAdapter::class,
    ListedJobPersistenceAdapter::class,
    OutboxWriter::class,
    OutboxRelay::class,
)
class CommonWiring {
    /** Partitions are also how many job-workers crawl at once. */
    @Bean
    fun jobsCrawlTopic(
        @Value("\${kafka.partitions:3}") partitions: Int,
        @Value("\${kafka.replicas:1}") replicas: Int,
    ): NewTopic = topic(Topics.JOBS_CRAWL, partitions, replicas)

    /** Partitions are how far the cv-worker can scale out: one consumer each. See decisions/messaging.md. */
    @Bean
    fun cvRequestedTopic(
        @Value("\${kafka.partitions:3}") partitions: Int,
        @Value("\${kafka.replicas:1}") replicas: Int,
    ): NewTopic = topic(Topics.CV_REQUESTED, partitions, replicas)

    @Bean
    fun cvProgressTopic(
        @Value("\${kafka.partitions:3}") partitions: Int,
        @Value("\${kafka.replicas:1}") replicas: Int,
    ): NewTopic = topic(Topics.CV_PROGRESS, partitions, replicas)

    /** Written by the cv-worker, as it holds the LLM. */
    @Bean
    fun jobsFitTopic(
        @Value("\${kafka.partitions:3}") partitions: Int,
        @Value("\${kafka.replicas:1}") replicas: Int,
    ): NewTopic = topic(Topics.JOBS_FIT, partitions, replicas)

    @Bean
    fun outboxSchedule(relay: OutboxRelay): OutboxSchedule = OutboxSchedule(relay)

    private fun topic(
        name: String,
        partitions: Int,
        replicas: Int,
    ): NewTopic =
        TopicBuilder
            .name(name)
            .partitions(partitions)
            .replicas(replicas)
            .build()
}

/** Sends the outbox every moment. Each instance runs one; the relay's row locks keep them apart. */
class OutboxSchedule(
    private val relay: OutboxRelay,
) {
    @Scheduled(fixedDelayString = "\${outbox.relay-delay-ms:500}")
    fun relay() {
        relay.relay()
    }
}
