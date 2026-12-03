package com.skill2career.domain.profile.model

import org.assertj.core.api.Assertions.assertThatThrownBy
import kotlin.test.Test

class OwnerIdTest {
    @Test
    fun `an owner needs an id`() {
        assertThatThrownBy { OwnerId(" ") }.isInstanceOf(IllegalArgumentException::class.java)
    }
}
