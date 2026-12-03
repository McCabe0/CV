package com.skill2career.adapter.common.messaging.message

import com.skill2career.adapter.common.messaging.Topics
import java.util.UUID

/** A summary for the cv-worker to write, on [Topics.JOBS_FIT]. Only its id, so the latest state is read. */
data class FitMessage(
    val eventId: UUID,
    val summaryId: Long,
) {
    fun write(): String = json.writeValueAsString(this)

    companion object {
        fun read(payload: String): FitMessage = json.readValue(payload, FitMessage::class.java)
    }
}
