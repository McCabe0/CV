package com.skill2career.application.profile.port.inbound

import com.skill2career.domain.profile.model.Profile

/**
 * Saves a candidate's profile. Each candidate has one, so a save replaces theirs. The id comes from the
 * store, never the caller, so no one can overwrite another's profile. The interviewer's facts are kept,
 * as the profile form does not send them.
 */
interface SaveProfileUseCase {
    fun save(profile: Profile): Profile
}
