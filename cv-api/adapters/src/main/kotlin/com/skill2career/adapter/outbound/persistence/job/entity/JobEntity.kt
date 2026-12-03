package com.skill2career.adapter.outbound.persistence.job.entity

import com.skill2career.domain.job.model.SourceType
import com.skill2career.domain.job.model.Workplace
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

/** The table's shape. The domain never sees it: its mapper translates. */
@Entity
@Table(name = "jobs")
class JobEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    var companyId: Long,
    @Enumerated(EnumType.STRING)
    var source: SourceType,
    var externalId: String,
    var title: String,
    var location: String?,
    var description: String,
    var applyUrl: String,
    @Enumerated(EnumType.STRING)
    var workplace: Workplace?,
    var firstSeenAt: Instant,
    var inactiveSince: Instant?,
    var updatedAt: Instant = Instant.now(),
) {
    @PrePersist
    @PreUpdate
    fun touch() {
        updatedAt = Instant.now()
    }
}
