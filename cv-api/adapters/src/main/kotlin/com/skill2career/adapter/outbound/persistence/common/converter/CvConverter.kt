package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.cv.model.Cv
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class CvConverter : JsonConverter<Cv>(object : TypeReference<Cv>() {})
