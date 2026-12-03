package com.skill2career.adapter.common.messaging.message

import com.skill2career.adapter.common.messaging.Topics
import java.util.UUID

/** A crawl of one company's board, on [Topics.JOBS_CRAWL]. Only the company's id: the worker reads the rest. */
data class CrawlMessage(
    val eventId: UUID,
    val companyId: Long,
) {
    fun write(): String = json.writeValueAsString(this)

    companion object {
        fun read(payload: String): CrawlMessage = json.readValue(payload, CrawlMessage::class.java)
    }
}
