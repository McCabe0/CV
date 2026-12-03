package com.skill2career.adapter.outbound.persistence.job.entity

import com.skill2career.domain.job.model.SourceType
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "tracked_companies")
class TrackedCompanyEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    var name: String,
    @Enumerated(EnumType.STRING)
    var source: SourceType,
    var boardToken: String,
    var untrackedAt: Instant? = null,
)
