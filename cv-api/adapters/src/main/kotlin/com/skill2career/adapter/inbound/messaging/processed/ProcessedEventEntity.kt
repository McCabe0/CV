package com.skill2career.adapter.inbound.messaging.processed

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** An event a consumer has handled. */
@Entity
@Table(name = "processed_events")
class ProcessedEventEntity(
    @Id
    var eventId: UUID,
    var processedAt: Instant = Instant.now(),
)
