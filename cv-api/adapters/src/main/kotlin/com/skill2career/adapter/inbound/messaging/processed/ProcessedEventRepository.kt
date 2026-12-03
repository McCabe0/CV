package com.skill2career.adapter.inbound.messaging.processed

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ProcessedEventRepository : JpaRepository<ProcessedEventEntity, UUID>
