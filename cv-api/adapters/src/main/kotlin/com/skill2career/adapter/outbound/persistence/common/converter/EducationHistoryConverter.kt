package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.profile.model.Education
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class EducationHistoryConverter : JsonConverter<List<Education>>(object : TypeReference<List<Education>>() {})
