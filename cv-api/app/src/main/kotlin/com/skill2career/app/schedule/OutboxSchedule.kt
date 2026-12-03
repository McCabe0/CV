package com.skill2career.app.schedule

import com.skill2career.adapter.outbound.messaging.outbox.OutboxRelay
import org.springframework.scheduling.annotation.Scheduled

/** Sends the outbox every moment. Each instance runs one; the relay's row locks keep them apart. */
class OutboxSchedule(
    private val relay: OutboxRelay,
) {
    @Scheduled(fixedDelayString = "\${outbox.relay-delay-ms:500}")
    fun relay() {
        relay.relay()
    }
}
