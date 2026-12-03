package com.skill2career.adapter.outbound.persistence.common.converter

import jakarta.persistence.Converter
import tools.jackson.core.type.TypeReference

/** A list of strings as a json array. */
@Converter
class StringListConverter : JsonConverter<List<String>>(object : TypeReference<List<String>>() {})
