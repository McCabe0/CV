package com.skill2career.adapter.outbound.persistence.job.entity

import com.skill2career.domain.job.model.CrawlOutcome
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/** A company's latest crawl. The company's id is its key, so each crawl replaces the one before. */
@Entity
@Table(name = "crawl_results")
class CrawlResultEntity(
    @Id
    var companyId: Long,
    @Column(name = "crawled_at")
    var at: Instant,
    @Enumerated(EnumType.STRING)
    var outcome: CrawlOutcome,
    var found: Int,
    var added: Int,
    var closed: Int,
    var error: String?,
)
