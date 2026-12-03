package com.skill2career.adapter.outbound.messaging.outbox.entity

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** A message waiting to be sent, saved in the same transaction as the change it announces. */
@Entity
@Table(name = "outbox")
class OutboxEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    var eventId: UUID,
    var topic: String,
    var messageKey: String,
    var payload: String,
    var createdAt: Instant = Instant.now(),
    var sentAt: Instant? = null,
)
