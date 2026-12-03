package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.cv.model.Answer
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class AnswersConverter : JsonConverter<List<Answer>>(object : TypeReference<List<Answer>>() {})
