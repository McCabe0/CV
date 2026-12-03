package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.cv.model.Round
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class RoundsConverter : JsonConverter<List<Round>>(object : TypeReference<List<Round>>() {})
