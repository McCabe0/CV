package com.skill2career.application.profile

import com.skill2career.domain.profile.model.Fact
import com.skill2career.domain.profile.model.OwnerId
import com.skill2career.domain.profile.model.ProfileFixtures.profile
import org.assertj.core.api.Assertions.assertThat
import kotlin.test.Test

class SaveProfileTest {
    private val store = InMemoryProfileStore()
    private val saveProfile = SaveProfile(store)

    @Test
    fun `saves a new profile, giving it an id`() {
        val saved = saveProfile.save(profile())

        assertThat(saved.id).isNotNull()
        assertThat(store.findByOwner(saved.ownerId)).isEqualTo(saved)
    }

    @Test
    fun `replaces the owner's profile, keeping its id, so each user has one`() {
        val first = saveProfile.save(profile(name = "First"))

        val second = saveProfile.save(profile(name = "Second"))

        assertThat(second.id).isEqualTo(first.id)
        assertThat(store.findByOwner(first.ownerId)!!.name).isEqualTo("Second")
        assertThat(store.count()).isEqualTo(1)
    }

    @Test
    fun `ignores an id sent in, so no one can overwrite another's profile`() {
        val theirs = saveProfile.save(profile(ownerId = OwnerId("someone-else")))

        val mine = saveProfile.save(profile(id = theirs.id))

        assertThat(mine.id).isNotEqualTo(theirs.id)
        assertThat(store.findByOwner(OwnerId("someone-else"))).isEqualTo(theirs)
    }

    @Test
    fun `keeps the interviewer's facts, which the profile form does not send`() {
        val withFacts = store.save(profile().withFacts(listOf(Fact("By how much?", "By 40%"))))

        val saved = saveProfile.save(profile(name = "New name"))

        assertThat(saved.facts).isEqualTo(withFacts.facts)
    }
}
