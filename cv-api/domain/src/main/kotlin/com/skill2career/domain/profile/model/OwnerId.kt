package com.skill2career.domain.profile.model

/** Who a profile belongs to: their keycloak subject. */
@JvmInline
value class OwnerId(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "an owner needs an id" }
    }
}
