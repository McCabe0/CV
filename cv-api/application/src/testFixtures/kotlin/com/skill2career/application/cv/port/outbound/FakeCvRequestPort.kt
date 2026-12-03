package com.skill2career.application.cv.port.outbound

import com.skill2career.application.cv.model.CvRequestSummary
import com.skill2career.domain.cv.model.CvRequest
import com.skill2career.domain.profile.model.OwnerId
import java.time.Duration
import java.time.Instant

/** Each new request is made a minute after the last, so the newest is always clear. */
class FakeCvRequestPort : CvRequestPort {
    private val requests = mutableMapOf<Long, CvRequest>()
    private val createdAt = mutableMapOf<Long, Instant>()
    private var nextId = 1L
    val saves = mutableListOf<CvRequest>()

    val queued = mutableListOf<Long>()

    override fun save(
        request: CvRequest,
        queueWork: Boolean,
    ): CvRequest {
        val saved = if (request.id == null) request.copy(id = nextId++) else request
        createdAt.getOrPut(saved.id!!) { FIRST_CREATED.plus(Duration.ofMinutes(createdAt.size.toLong())) }
        requests[saved.id!!] = saved
        saves += saved
        if (queueWork) queued.add(saved.id!!)
        return saved
    }

    override fun find(id: Long): CvRequest? = requests[id]

    override fun delete(id: Long) {
        requests.remove(id)
    }

    override fun summariesFor(
        ownerId: OwnerId,
        limit: Int,
    ): List<CvRequestSummary> =
        requests.values
            .filter { it.ownerId == ownerId }
            .map { CvRequestSummary(id = it.id!!, status = it.status, jobId = it.jobId, createdAt = createdAt.getValue(it.id!!)) }
            .sortedByDescending { it.createdAt }
            .take(limit)

    companion object {
        val FIRST_CREATED: Instant = Instant.parse("2026-11-01T09:00:00Z")
    }
}
