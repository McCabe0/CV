package com.skill2career.adapter.outbound.persistence.common.converter

import com.skill2career.domain.profile.model.Fact
import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

@Converter
class FactsConverter : JsonConverter<List<Fact>>(object : TypeReference<List<Fact>>() {})
