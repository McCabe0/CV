package com.skill2career.adapter.inbound.web.profile.dto.request

import com.fasterxml.jackson.annotation.JsonIgnore
import com.skill2career.domain.profile.model.Education
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

@Schema(description = "A qualification the candidate has, or is studying for.")
data class EducationRequest(
    @field:NotBlank @field:Size(max = 150)
    @field:Schema(example = "BSc Computer Science")
    val qualification: String,
    @field:NotBlank @field:Size(max = 150)
    @field:Schema(example = "University of Leeds")
    val institution: String,
    @field:Pattern(regexp = ProfileValidation.MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month.", example = "2014-09")
    val startDate: String? = null,
    @field:Pattern(regexp = ProfileValidation.MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month. Empty while still studying.")
    val endDate: String? = null,
    @field:Size(max = 50)
    @field:Schema(example = "First class honours")
    val grade: String? = null,
    @field:Size(max = 1000)
    val details: String? = null,
) {
    @get:JsonIgnore
    @get:AssertTrue(message = ProfileValidation.ENDS_AFTER_START)
    val datesInOrder: Boolean get() = ProfileValidation.inOrder(startDate, endDate)
}
