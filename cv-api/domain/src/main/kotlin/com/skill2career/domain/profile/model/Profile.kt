package com.skill2career.domain.profile.model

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
