package com.skill2career.adapter.inbound.web.cv.mapper

import com.skill2career.adapter.inbound.web.cv.dto.response.CvResponse
import com.skill2career.adapter.inbound.web.cv.dto.response.CvRoleResponse
import com.skill2career.domain.cv.model.Cv

/** The finished CV, as the api gives it. */
object CvMapper {
    fun toResponse(cv: Cv) =
        CvResponse(
            summary = cv.summary,
            skills = cv.skills,
            roles = cv.roles.map { CvRoleResponse(it.title, it.company, it.dates, it.bullets) },
            education = cv.education,
            projects = cv.projects,
            certifications = cv.certifications,
            languages = cv.languages,
        )
}
