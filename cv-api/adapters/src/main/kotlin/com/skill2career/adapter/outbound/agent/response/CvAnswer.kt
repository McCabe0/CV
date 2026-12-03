package com.skill2career.adapter.outbound.agent.response

import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.CvRole

/** The writer's draft, as json. Kept apart from the domain's Cv, so the schema can change on its own. */
internal data class CvAnswer(
    val summary: String,
    val skills: List<String>,
    val roles: List<RoleAnswer>,
    val education: List<String>,
    val projects: List<String>,
    val certifications: List<String>,
    val languages: List<String>,
) {
    fun toCv() =
        Cv(
            summary = summary,
            skills = skills,
            roles = roles.map { CvRole(it.title, it.company, it.dates.ifBlank { null }, it.bullets) },
            education = education,
            projects = projects,
            certifications = certifications,
            languages = languages,
        )
}
