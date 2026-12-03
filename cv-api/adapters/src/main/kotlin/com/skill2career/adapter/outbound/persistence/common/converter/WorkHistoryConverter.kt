package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.profile.model.WorkExperience
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class WorkHistoryConverter : JsonConverter<List<WorkExperience>>(object : TypeReference<List<WorkExperience>>() {})
