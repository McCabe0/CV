package com.skill2career.adapter.common.messaging.message

import com.skill2career.adapter.common.messaging.Topics
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import java.util.UUID

internal val json = JsonMapper.builder().addModule(KotlinModule.Builder().build()).build()

/**
 * A message about one CV request, on [Topics.CV_REQUESTED] or [Topics.CV_PROGRESS]. Only its id: a
 * consumer reads the request itself, so it always acts on its latest state. The event id lets a consumer
 * tell a message delivered twice.
 */
data class RequestMessage(
    val eventId: UUID,
    val requestId: Long,
) {
    fun write(): String = json.writeValueAsString(this)

    companion object {
        fun read(payload: String): RequestMessage = json.readValue(payload, RequestMessage::class.java)
    }
}
