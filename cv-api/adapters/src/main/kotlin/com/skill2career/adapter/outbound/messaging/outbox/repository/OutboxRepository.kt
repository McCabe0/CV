package com.skill2career.adapter.outbound.messaging.outbox.repository

import com.skill2career.adapter.outbound.messaging.outbox.entity.OutboxEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface OutboxRepository : JpaRepository<OutboxEntity, Long> {
    /** The oldest unsent messages, locked, skipping any another instance's relay holds, so none is sent twice at once. */
    @Query(
        value = "SELECT * FROM {h-schema}outbox WHERE sent_at IS NULL ORDER BY id LIMIT :limit FOR UPDATE SKIP LOCKED",
        nativeQuery = true,
    )
    fun nextUnsent(limit: Int): List<OutboxEntity>
}
