package com.skill2career.domain.profile

/** Who a profile belongs to: their keycloak subject. */
@JvmInline
value class OwnerId(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "an owner needs an id" }
    }
}

data class Contact(
    val email: String? = null,
    val phone: String? = null,
    val linkedin: String? = null,
    val portfolio: String? = null,
)

/** A role the candidate has held. Dates are as given, eg `2021-03`; no end date while it is current. */
data class WorkExperience(
    val company: String,
    val title: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val bullets: List<String> = emptyList(),
    val location: String? = null,
)

/** A qualification, and where and when it was studied for. */
data class Education(
    val qualification: String,
    val institution: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val grade: String? = null,
    /** Modules, a thesis, awards: anything else worth saying. */
    val details: String? = null,
) {
    init {
        require(qualification.isNotBlank()) { "education needs its qualification" }
        require(institution.isNotBlank()) { "education needs where it was studied" }
    }
}

/** Something the candidate told the interviewer: as much a fact for their CVs as the rest of the profile. */
data class Fact(
    val question: String,
    val answer: String,
) {
    init {
        require(question.isNotBlank()) { "a fact needs its question" }
        require(answer.isNotBlank()) { "a fact needs an answer" }
    }
}

/** The same question, however it is spaced or cased. Outside the class, so it is never saved with it. */
private val Fact.key: String get() = question.trim().lowercase()

/** What a candidate tells us about themselves. Everything the CV agents may say comes from here. */
data class Profile(
    val id: Long? = null,
    val ownerId: OwnerId,
    val name: String,
    val skills: Skills,
    /** A summary of their experience, in their words. Optional once they give a job. */
    val experience: String? = null,
    /** Education told as text: older profiles', or training that is not a qualification. */
    val education: String? = null,
    val targetRole: String? = null,
    val yearsOfExperience: String? = null,
    val location: String? = null,
    val workAuthorization: String? = null,
    val projects: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val contact: Contact = Contact(),
    val workHistory: List<WorkExperience> = emptyList(),
    val educationHistory: List<Education> = emptyList(),
    /** The interviewer's answers, kept so a later CV uses them and the same question is not asked again. */
    val facts: List<Fact> = emptyList(),
) {
    init {
        require(name.isNotBlank()) { "a profile needs a name" }
        require(!experience.isNullOrBlank() || workHistory.isNotEmpty()) {
            "a profile needs a job, or a summary of experience"
        }
        require(!education.isNullOrBlank() || educationHistory.isNotEmpty()) { "a profile needs education" }
    }

    /** Adds the candidate's new answers. A newer answer to a question replaces the older, in its place. */
    fun withFacts(new: List<Fact>): Profile {
        val newer = new.associateBy { it.key }
        val kept = facts.map { newer[it.key] ?: it }
        return copy(facts = kept + new.filter { fact -> kept.none { it.key == fact.key } })
    }
}
