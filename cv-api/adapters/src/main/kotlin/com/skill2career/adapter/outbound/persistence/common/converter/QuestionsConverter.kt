package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.cv.model.Question
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class QuestionsConverter : JsonConverter<List<Question>>(object : TypeReference<List<Question>>() {})
