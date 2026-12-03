package com.skill2career.adapter.outbound.persistence.common.converter

import jakarta.persistence.AttributeConverter
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule

// Values the domain derives, eg a review's approval, are written too, but ignored when read back.
private val json =
    JsonMapper
        .builder()
        .addModule(KotlinModule.Builder().build())
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()

/** A value as json, in a text column. */
abstract class JsonConverter<T : Any>(
    private val type: TypeReference<T>,
) : AttributeConverter<T, String> {
    override fun convertToDatabaseColumn(attribute: T?): String? = attribute?.let(json::writeValueAsString)

    override fun convertToEntityAttribute(dbData: String?): T? = dbData?.let { json.readValue(it, type) }
}
