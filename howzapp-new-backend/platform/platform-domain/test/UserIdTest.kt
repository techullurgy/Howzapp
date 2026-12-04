package com.techullurgy.howzapp.server.platform.domain

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class UserIdTest {
    @Test
    fun `keeps a valid id`() {
        assertEquals("user-1", UserId("user-1").value)
    }

    @Test
    fun `rejects a blank id`() {
        assertThrows<IllegalArgumentException> { UserId(" ") }
    }

    @Test
    fun `rejects an id longer than the limit`() {
        assertThrows<IllegalArgumentException> { UserId("x".repeat(UserId.MAX_LENGTH + 1)) }
    }
}
