package com.skill2career.adapter.web.profile

import com.fasterxml.jackson.annotation.JsonIgnore
import com.skill2career.domain.profile.model.Contact
import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.Skills
import com.skill2career.domain.profile.model.WorkExperience
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

private const val WEB_URL = "^https?://\\S+$"

/** A year, or a year and month: `2021` or `2021-03`. Blank is taken as not given. */
private const val MONTH_OR_YEAR = "^(\\d{4}(-(0[1-9]|1[0-2]))?)?$"
private const val ENDS_AFTER_START = "the end date must not be before the start date"

/**
 * Whether the end is not before the start, comparing only as far as both go, so `2021` does not end before
 * `2021-03`. Missing or badly formed dates are left to the other checks.
 */
private fun inOrder(
    start: String?,
    end: String?,
): Boolean {
    val format = Regex(MONTH_OR_YEAR)
    if (start.isNullOrBlank() || end.isNullOrBlank() || !format.matches(start) || !format.matches(end)) return true
    val length = minOf(start.length, end.length)
    return end.take(length) >= start.take(length)
}

@Schema(description = "A role the candidate has held.")
data class WorkExperienceRequest(
    @field:NotBlank @field:Size(max = 100)
    val company: String,
    @field:NotBlank @field:Size(max = 100)
    val title: String,
    @field:Pattern(regexp = MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month.", example = "2021-03")
    val startDate: String? = null,
    @field:Pattern(regexp = MONTH_OR_YEAR)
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
    @get:AssertTrue(message = ENDS_AFTER_START)
    val datesInOrder: Boolean get() = inOrder(startDate, endDate)
}

@Schema(description = "A qualification the candidate has, or is studying for.")
data class EducationRequest(
    @field:NotBlank @field:Size(max = 150)
    @field:Schema(example = "BSc Computer Science")
    val qualification: String,
    @field:NotBlank @field:Size(max = 150)
    @field:Schema(example = "University of Leeds")
    val institution: String,
    @field:Pattern(regexp = MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month.", example = "2014-09")
    val startDate: String? = null,
    @field:Pattern(regexp = MONTH_OR_YEAR)
    @field:Schema(description = "A year, or a year and month. Empty while still studying.")
    val endDate: String? = null,
    @field:Size(max = 50)
    @field:Schema(example = "First class honours")
    val grade: String? = null,
    @field:Size(max = 1000)
    val details: String? = null,
) {
    @get:JsonIgnore
    @get:AssertTrue(message = ENDS_AFTER_START)
    val datesInOrder: Boolean get() = inOrder(startDate, endDate)
}

@Schema(
    description =
        "What the candidate tells us about themselves. The CV is written only from this. It needs a job in " +
            "workHistory or a summary in experience, and a qualification in educationHistory or education.",
)
data class ProfileRequest(
    @field:NotBlank @field:Size(max = 100)
    @field:Schema(example = "Casey Candidate")
    val name: String,
    @field:NotEmpty @field:Size(max = 50)
    @field:Schema(description = "Each once; case and spaces are ignored.", example = "[\"Kotlin\", \"SQL\"]")
    val skills: List<
        @NotBlank
        @Size(max = 50)
        String,
    >,
    @field:Size(max = 5000)
    @field:Schema(description = "A summary of their experience. Needed only without a job in workHistory.")
    val experience: String? = null,
    @field:Size(max = 2000)
    @field:Schema(description = "Education as text. Needed only without a qualification in educationHistory.")
    val education: String? = null,
    @field:Size(max = 100)
    val targetRole: String? = null,
    @field:Size(max = 20)
    val yearsOfExperience: String? = null,
    @field:Size(max = 100)
    val location: String? = null,
    @field:Size(max = 100)
    val workAuthorization: String? = null,
    @field:Size(max = 20)
    val projects: List<
        @NotBlank
        @Size(max = 500)
        String,
    > = emptyList(),
    @field:Size(max = 20)
    val certifications: List<
        @NotBlank
        @Size(max = 200)
        String,
    > = emptyList(),
    @field:Size(max = 20)
    val languages: List<
        @NotBlank
        @Size(max = 50)
        String,
    > = emptyList(),
    @field:Email @field:Size(max = 254)
    val email: String? = null,
    @field:Size(max = 30)
    val phone: String? = null,
    @field:Pattern(regexp = WEB_URL) @field:Size(max = 300)
    val linkedin: String? = null,
    @field:Pattern(regexp = WEB_URL) @field:Size(max = 300)
    val portfolio: String? = null,
    @field:Size(max = 30)
    val workHistory: List<
        @Valid
        WorkExperienceRequest,
    > = emptyList(),
    @field:Size(max = 20)
    val educationHistory: List<
        @Valid
        EducationRequest,
    > = emptyList(),
) {
    fun toProfile(ownerId: OwnerId): Profile =
        Profile(
            ownerId = ownerId,
            name = name.trim(),
            skills = Skills(skills),
            experience = experience?.ifBlank { null },
            education = education?.ifBlank { null },
            targetRole = targetRole,
            yearsOfExperience = yearsOfExperience,
            location = location,
            workAuthorization = workAuthorization,
            projects = projects,
            certifications = certifications,
            languages = languages,
            contact = Contact(email = email, phone = phone, linkedin = linkedin, portfolio = portfolio),
            workHistory =
                workHistory.map {
                    WorkExperience(
                        company = it.company,
                        title = it.title,
                        startDate = it.startDate?.ifBlank { null },
                        endDate = it.endDate?.ifBlank { null },
                        bullets = it.bullets,
                        location = it.location?.ifBlank { null },
                    )
                },
            educationHistory =
                educationHistory.map {
                    Education(
                        qualification = it.qualification,
                        institution = it.institution,
                        startDate = it.startDate?.ifBlank { null },
                        endDate = it.endDate?.ifBlank { null },
                        grade = it.grade?.ifBlank { null },
                        details = it.details?.ifBlank { null },
                    )
                },
        )
}
