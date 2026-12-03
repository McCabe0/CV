package com.skill2career.adapter.inbound.web.admin.dto.request

import com.skill2career.adapter.inbound.web.admin.dto.SourceTypeDto
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "A company's job board to track.")
data class TrackCompanyRequest(
    @field:NotBlank @field:Size(max = 100)
    @field:Schema(example = "Stripe")
    val name: String,
    val source: SourceTypeDto,
    @field:NotBlank @field:Size(max = 100)
    @field:Pattern(regexp = "^\\s*[A-Za-z0-9][A-Za-z0-9._-]*\\s*$")
    @field:Schema(description = "The company's name on its board, as in its board's url.", example = "stripe")
    val boardToken: String,
)
