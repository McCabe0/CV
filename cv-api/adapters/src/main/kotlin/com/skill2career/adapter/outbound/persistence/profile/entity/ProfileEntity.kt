package com.skill2career.adapter.outbound.persistence.profile.entity

import com.skill2career.adapter.outbound.persistence.common.converter.EducationHistoryConverter
import com.skill2career.adapter.outbound.persistence.common.converter.FactsConverter
import com.skill2career.adapter.outbound.persistence.common.converter.StringListConverter
import com.skill2career.adapter.outbound.persistence.common.converter.WorkHistoryConverter
import com.skill2career.domain.profile.model.Education
import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.WorkExperience
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

/** The table's shape. The domain never sees it: its mapper translates. */
@Entity
@Table(name = "user_profiles")
class ProfileEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    var ownerId: String,
    var name: String,
    @Convert(converter = StringListConverter::class)
    var skills: List<String>,
    var experience: String?,
    var education: String?,
    var targetRole: String?,
    var yearsOfExperience: String?,
    var location: String?,
    var workAuthorization: String?,
    @Convert(converter = StringListConverter::class)
    var projects: List<String>,
    @Convert(converter = StringListConverter::class)
    var certifications: List<String>,
    @Convert(converter = StringListConverter::class)
    var languages: List<String>,
    var email: String?,
    var phone: String?,
    var linkedin: String?,
    var portfolio: String?,
    @Column(name = "work_history_json")
    @Convert(converter = WorkHistoryConverter::class)
    var workHistory: List<WorkExperience>,
    @Column(name = "education_history_json")
    @Convert(converter = EducationHistoryConverter::class)
    var educationHistory: List<Education>,
    @Column(name = "facts_json")
    @Convert(converter = FactsConverter::class)
    var facts: List<Fact>,
    var createdAt: Instant = Instant.now(),
    var updatedAt: Instant = Instant.now(),
) {
    @PrePersist
    @PreUpdate
    fun touch() {
        updatedAt = Instant.now()
    }
}
