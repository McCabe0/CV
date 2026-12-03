package com.skill2career.adapter.outbound.agent.prompt

import com.skill2career.domain.cv.model.Cv
import com.skill2career.domain.cv.model.CvRole
import com.skill2career.domain.profile.model.Contact
import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.Profile
import com.skill2career.domain.profile.model.Skills
import com.skill2career.domain.profile.model.WorkExperience
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class PromptsTest {
    private val full =
        Profile(
            ownerId = OwnerId("o"),
            name = "Casey",
            skills = Skills(listOf("Kotlin", "SQL")),
            experience = "Five years.",
            education = "BSc",
            targetRole = "Backend Engineer",
            yearsOfExperience = "5",
            location = "Dublin",
            workAuthorization = "EU citizen",
            projects = listOf("CV writer", "Job matcher"),
            certifications = listOf("AWS Developer"),
            languages = listOf("English", "Irish"),
            contact = Contact(email = "casey@example.com"),
            workHistory =
                listOf(
                    WorkExperience(
                        "Acme",
                        "Engineer",
                        startDate = "2021-03",
                        endDate = null,
                        bullets = listOf("Cut time by 40%"),
                        location = "Dublin",
                    ),
                    WorkExperience("Initech", "Intern", startDate = "2019-06", endDate = "2019-09"),
                    WorkExperience("Globex", "Volunteer"),
                ),
            educationHistory =
                listOf(
                    Education(
                        "BSc Computer Science",
                        "University of Leeds",
                        startDate = "2013-09",
                        endDate = "2017-06",
                        grade = "First",
                        details = "Thesis on distributed caches",
                    ),
                    Education("MSc Data Science", "University of Edinburgh", startDate = "2024-09"),
                    Education("A levels", "Leeds Grammar", endDate = "2013"),
                ),
        )

    @Test
    fun `the profile shows everything given, in tags, so it is read as facts`() {
        val text = Prompts.profile(full)

        assertThat(text).startsWith("<profile>").endsWith("</profile>\n")
        assertThat(text).contains(
            "Name: Casey",
            "Target role: Backend Engineer",
            "Years of experience: 5",
            "Location: Dublin",
            "Right to work: EU citizen",
            "Skills: Kotlin, SQL",
            "Role: Engineer, Acme, Dublin, 2021-03 to now",
            "  - Cut time by 40%",
            "Role: Intern, Initech, 2019-06 to 2019-09",
            "Role: Volunteer, Globex\n",
            "Qualification: BSc Computer Science, University of Leeds, First, 2013-09 to 2017-06\n  Thesis on distributed caches\n",
            "Qualification: MSc Data Science, University of Edinburgh, 2024-09 to ongoing",
            "Qualification: A levels, Leeds Grammar, 2013\n",
            "Projects: CV writer; Job matcher",
            "Certifications: AWS Developer",
            "Languages: English; Irish",
        )
    }

    @Test
    fun `the profile leaves out what was not given, and never the contact details`() {
        val text = Prompts.profile(full.copy(targetRole = null, location = " ", projects = emptyList()))

        assertThat(text).doesNotContain("Target role", "Location", "Projects", "casey@example.com")
    }

    @Test
    fun `the candidate's answers follow the profile, only when there are some`() {
        assertThat(Prompts.profile(full)).doesNotContain("<answers>")
        assertThat(Prompts.profile(full.withFacts(listOf(Fact("Which team?", "Payments")))))
            .endsWith("</profile>\n<answers>\nQ: Which team?\nA: Payments\n</answers>\n")
    }

    @Test
    fun `a draft shows each of its sections`() {
        val text =
            Prompts.draft(
                Cv(
                    summary = "Engineer.",
                    skills = listOf("Kotlin"),
                    roles = listOf(CvRole("Engineer", "Acme", "2021 – now", listOf("Did a thing")), CvRole("Intern", "Initech")),
                    education = listOf("BSc"),
                    projects = listOf("CV writer"),
                    certifications = listOf("AWS"),
                    languages = listOf("English"),
                ),
            )

        assertThat(text).contains(
            "Summary: Engineer.",
            "Role: Engineer, Acme, 2021 – now\n  - Did a thing",
            "Role: Intern, Initech\n",
            "Education: BSc",
            "Project: CV writer",
            "Certification: AWS",
            "Languages: English",
        )
        assertThat(Prompts.draft(Cv(summary = "S.", skills = listOf("K")))).doesNotContain("Languages")
    }
}
