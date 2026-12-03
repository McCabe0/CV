package com.skill2career.adapter.outbound.agent.response

internal data class RoleAnswer(
    val title: String,
    val company: String,
    val dates: String,
    val bullets: List<String>,
)
