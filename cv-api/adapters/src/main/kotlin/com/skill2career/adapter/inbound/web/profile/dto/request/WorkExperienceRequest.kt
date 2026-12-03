package com.skill2career.adapter.inbound.web.profile.dto.request

import com.fasterxml.jackson.annotation.JsonIgnore
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "A role the candidate has held.")
data class WorkExperienceRequest(
    @field:NotBlank @field:Size(max = 100)
    val company: String,
    @field:NotBlank @field:Size(max = 100)
    val title: String,
    @field:Pattern(regexp = ProfileValidation.MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month.", example = "2021-03")
    val startDate: String? = null,
    @field:Pattern(regexp = ProfileValidation.MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month. Empty while the role is current.")
    val endDate: String? = null,
    @field:Size(max = 20)
    val bullets: List<
        @NotBlank
        @Size(max = 500)
        String,
    > = emptyList(),
    @field:Size(max = 100)
    @field:Schema(example = "Dublin")
    val location: String? = null,
) {
    @get:JsonIgnore
    @get:AssertTrue(message = ProfileValidation.ENDS_AFTER_START)
    val datesInOrder: Boolean get() = ProfileValidation.inOrder(startDate, endDate)
}
