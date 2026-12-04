package com.techullurgy.howzapp.server.platform.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DomainExceptionTest {
    private class ThingNotFound(id: String) : DomainException.NotFound("Thing $id not found", "thing.not_found")

    @Test
    fun `service errors extend a fixed kind and keep their code`() {
        val error: DomainException = ThingNotFound("42")

        assertIs<DomainException.NotFound>(error)
        assertEquals("thing.not_found", error.code)
        assertEquals("Thing 42 not found", error.message)
    }
}
