package com.skill2career.adapter.inbound.web.profile.dto.request

import com.skill2career.domain.profile.model.Contact
import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.Skills
import com.skill2career.domain.profile.model.WorkExperience
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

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
    @field:Pattern(regexp = ProfileValidation.WEB_URL) @field:Size(max = 300)
    val linkedin: String? = null,
    @field:Pattern(regexp = ProfileValidation.WEB_URL) @field:Size(max = 300)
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
)
