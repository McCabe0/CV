package com.skill2career.adapter.outbound.agent

import com.skill2career.adapter.outbound.agent.guide.CvGuide
import com.skill2career.adapter.outbound.agent.guide.Guidance
import com.skill2career.application.cv.model.Brief
import com.skill2career.domain.cv.model.CvFixtures.cv
import com.skill2career.domain.cv.model.CvFixtures.rejected
import com.skill2career.domain.cv.model.CvRole
import com.skill2career.domain.cv.model.Issue
import com.skill2career.domain.cv.model.IssueKind
import com.skill2career.domain.cv.model.Question
import com.skill2career.domain.cv.model.Review
import com.skill2career.domain.cv.model.Round
import com.skill2career.domain.job.model.JobFixtures.job
import com.skill2career.domain.job.model.JobFixtures.posting
import com.skill2career.domain.job.model.ListedJob
import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class LlmAgentsTest {
    private val answered = profile().withFacts(listOf(Fact("By how much did you cut settlement time?", "By 40%")))
    private val brief = Brief(answered)

    /** A guide that says which role it was asked for, with an example for it. */
    private var exampleGiven: String? = "**Summary**\nAn example CV."
    private val roleAsked = mutableListOf<String?>()
    private val guide =
        CvGuide { role ->
            roleAsked += role
            Guidance(guide = "THE GUIDE: bullets show results.", example = exampleGiven)
        }

    private val cvJson =
        """
        {
          "summary": "Backend engineer.",
          "skills": ["Kotlin", "SQL"],
          "roles": [{"title": "Engineer", "company": "Acme", "dates": "", "bullets": ["Cut time by 40%"]}],
          "education": ["BSc"], "projects": [], "certifications": [], "languages": ["English"]
        }
        """.trimIndent()

    @Test
    fun `the interviewer's questions are numbered from one`() {
        val llm = ScriptedLlm("""{"questions": [{"question": "By how much?"}, {"question": "Which team?"}]}""")

        val questions = LlmInterviewer(llm).questionsFor(profile())

        assertThat(questions).containsExactly(Question(1, "By how much?"), Question(2, "Which team?"))
    }

    @Test
    fun `the interviewer is shown the profile, and asked for at most five questions`() {
        val llm = ScriptedLlm("""{"questions": []}""")

        LlmInterviewer(llm).questionsFor(profile())

        val request = llm.requests.single()
        assertThat(request.prompt).contains("Casey Candidate", "Backend Engineer", "Acme Payments", "Cut settlement time by 40%")
        assertThat(request.system).contains("at most 5")
        assertThat(request.schema["required"]).isEqualTo(listOf("questions"))
    }

    @Test
    fun `the interviewer is shown the answers already given, so it does not ask again`() {
        val llm = ScriptedLlm("""{"questions": []}""")

        LlmInterviewer(llm).questionsFor(answered)

        val request = llm.requests.single()
        assertThat(request.prompt).contains("By how much did you cut settlement time?", "By 40%")
        assertThat(request.system).contains("already answered")
    }

    @Test
    fun `the writer's draft becomes the CV, a blank date being none`() {
        val draft = LlmWriter(ScriptedLlm(cvJson), guide).write(brief)

        assertThat(draft.summary).isEqualTo("Backend engineer.")
        assertThat(draft.roles).containsExactly(CvRole("Engineer", "Acme", null, listOf("Cut time by 40%")))
        assertThat(draft.languages).containsExactly("English")
    }

    @Test
    fun `the writer is given the profile and the candidate's answers, and told never to invent`() {
        val llm = ScriptedLlm(cvJson)

        LlmWriter(llm, guide).write(brief)

        val request = llm.requests.single()
        assertThat(request.prompt).contains("Casey Candidate", "By how much did you cut settlement time?", "By 40%")
        assertThat(request.prompt).doesNotContain("Earlier draft")
        assertThat(request.system).contains("never invent")
    }

    @Test
    fun `after the first round, the writer is given its last draft and the critic's review`() {
        val llm = ScriptedLlm(cvJson)
        val lastRound =
            Round(
                1,
                cv(summary = "A vague summary."),
                rejected(65, Issue(IssueKind.GENERIC_SUMMARY, "Name the payments work")),
            )

        LlmWriter(llm, guide).write(brief.copy(lastRound = lastRound))

        assertThat(
            llm.requests.single().prompt,
        ).contains("Earlier draft", "A vague summary.", "65", "GENERIC_SUMMARY", "Name the payments work")
    }

    @Test
    fun `the critic's review becomes a review`() {
        val llm =
            ScriptedLlm(
                """{"score": 72, "approved": false, "issues": [{"kind": "NO_IMPACT", "detail": "Add numbers"}]}""",
            )

        val review = LlmCritic(llm, guide).review(brief, cv())

        assertThat(review).isEqualTo(Review(72, false, listOf(Issue(IssueKind.NO_IMPACT, "Add numbers"))))
    }

    @Test
    fun `the critic is shown the draft beside the facts it may use, and the rubric`() {
        val llm = ScriptedLlm("""{"score": 90, "approved": true, "issues": []}""")

        LlmCritic(llm, guide).review(brief, cv(summary = "The draft to check."))

        val request = llm.requests.single()
        assertThat(request.prompt).contains("The draft to check.", "Casey Candidate", "By 40%")
        assertThat(request.system).contains("INVENTED_FACT", "NO_IMPACT", "MISSING_KEYWORD", "GENERIC_SUMMARY")
    }

    @Test
    fun `a score out of range is an unusable answer, so the critic is asked again`() {
        val llm =
            ScriptedLlm(
                """{"score": 140, "approved": true, "issues": []}""",
                """{"score": 88, "approved": true, "issues": []}""",
            )

        assertThat(LlmCritic(llm, guide).review(brief, cv()).score).isEqualTo(88)
    }

    @Test
    fun `an issue of a kind the critic should not use is kept, as other`() {
        val llm = ScriptedLlm("""{"score": 70, "approved": false, "issues": [{"kind": "TYPO", "detail": "Teh"}]}""")

        assertThat(LlmCritic(llm, guide).review(brief, cv()).issues).containsExactly(Issue(IssueKind.OTHER, "Teh"))
    }

    @Test
    fun `a role's dates are kept when the writer gives them`() {
        val llm = ScriptedLlm(cvJson.replace("\"dates\": \"\"", "\"dates\": \"2021 – now\""))

        assertThat(
            LlmWriter(llm, guide)
                .write(brief)
                .roles
                .single()
                .dates,
        ).isEqualTo("2021 – now")
    }

    @Test
    fun `the writer drafts to the guide, with an example for the target role, for its style only`() {
        val llm = ScriptedLlm(cvJson)

        LlmWriter(llm, guide).write(brief)

        val request = llm.requests.single()
        assertThat(roleAsked).containsExactly("Backend Engineer")
        assertThat(request.system).contains("<guide>\nTHE GUIDE: bullets show results.\n</guide>")
        assertThat(request.prompt).contains("<example>", "An example CV.", "</example>")
        assertThat(request.prompt).contains("its style only, never its facts")
    }

    @Test
    fun `the writer is given no example when none fits the role`() {
        exampleGiven = null
        val llm = ScriptedLlm(cvJson)

        LlmWriter(llm, guide).write(brief)

        assertThat(llm.requests.single().prompt).doesNotContain("<example>")
    }

    @Test
    fun `the critic scores against the guide, and is shown no example, so it never checks facts against one`() {
        val llm = ScriptedLlm("""{"score": 90, "approved": true, "issues": []}""")

        LlmCritic(llm, guide).review(brief, cv())

        val request = llm.requests.single()
        assertThat(request.system).contains("<guide>\nTHE GUIDE: bullets show results.\n</guide>")
        assertThat(request.prompt).doesNotContain("An example CV.")
    }

    private val forJob =
        brief.copy(
            job =
                ListedJob(
                    job(id = 42, posting = posting(title = "Payments Platform Engineer", description = "We need Kafka and Terraform.")),
                    "Monzo",
                ),
        )

    @Test
    fun `the writer of a CV for one job is shown the job, and told to aim at it without taking facts from it`() {
        val llm = ScriptedLlm(cvJson)

        LlmWriter(llm, guide).write(forJob)

        val request = llm.requests.single()
        assertThat(request.prompt).contains("<job>", "Payments Platform Engineer", "Monzo", "We need Kafka and Terraform.", "</job>")
        assertThat(request.system).contains("aim this CV at the job", "never a source of facts")
    }

    @Test
    fun `the critic of a CV for one job checks it against the job's keywords, and never takes facts from it`() {
        val llm = ScriptedLlm("""{"score": 90, "approved": true, "issues": []}""")

        LlmCritic(llm, guide).review(forJob, cv())

        val request = llm.requests.single()
        assertThat(request.prompt).contains("<job>", "We need Kafka and Terraform.")
        assertThat(request.system).contains("the job's keywords", "never a source of facts")
    }

    @Test
    fun `a general CV shows neither the writer nor the critic a job`() {
        val writerLlm = ScriptedLlm(cvJson)
        val criticLlm = ScriptedLlm("""{"score": 90, "approved": true, "issues": []}""")

        LlmWriter(writerLlm, guide).write(brief)
        LlmCritic(criticLlm, guide).review(brief, cv())

        listOf(writerLlm, criticLlm).forEach { llm ->
            assertThat(llm.requests.single().prompt).doesNotContain("<job>")
            assertThat(llm.requests.single().system).doesNotContain("aim this CV at the job", "the job's keywords")
        }
    }
}
