package com.skill2career.adapter.outbound.messaging.outbox

import com.skill2career.adapter.outbound.messaging.outbox.repository.OutboxRepository
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Sends the outbox to kafka, in the order it was written. A message kafka refuses stops the run, so it
 * and those after it go next time, in order. Delivery is at least once: should the transaction fail after
 * a send, the message goes again, so every consumer handles a message delivered twice.
 */
@Component
@Transactional
class OutboxRelay(
    private val outbox: OutboxRepository,
    private val kafka: KafkaTemplate<String, String>,
) {
    fun relay(batch: Int = BATCH): Int {
        var sent = 0
        for (message in outbox.nextUnsent(batch)) {
            try {
                kafka.send(message.topic, message.messageKey, message.payload).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            } catch (failure: Exception) {
                log.warn("Kafka refused outbox message {}, it will be sent on the next run: {}", message.eventId, failure.message)
                break
            }
            message.sentAt = Instant.now()
            sent++
        }
        return sent
    }

    private companion object {
        const val BATCH = 100
        const val SEND_TIMEOUT_SECONDS = 10L
        val log = LoggerFactory.getLogger(OutboxRelay::class.java)
    }
}
