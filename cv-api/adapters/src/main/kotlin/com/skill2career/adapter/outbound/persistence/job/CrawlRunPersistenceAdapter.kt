package com.skill2career.adapter.outbound.persistence.job

import com.skill2career.application.job.port.outbound.CrawlRunPort
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/** The [CrawlRunPort] port: a row per day, its date the primary key, so postgres lets only one claim it. */
@Repository
@Transactional
class CrawlRunPersistenceAdapter(
    private val entityManager: EntityManager,
) : CrawlRunPort {
    override fun claim(day: LocalDate): Boolean =
        entityManager
            .createNativeQuery("INSERT INTO {h-schema}crawl_runs (run_date) VALUES (:day) ON CONFLICT DO NOTHING")
            .setParameter("day", day)
            .executeUpdate() == 1
}
