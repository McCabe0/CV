package com.skill2career.adapter.outbound.jobboard.config

import java.time.Duration

data class JobBoardSettings(
    val baseUrl: String,
    val timeout: Duration = Duration.ofSeconds(30),
)
