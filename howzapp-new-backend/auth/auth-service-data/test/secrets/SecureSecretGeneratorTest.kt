package com.techullurgy.howzapp.server.auth.data.secrets

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SecureSecretGeneratorTest {
    private val secrets = SecureSecretGenerator()

    @Test
    fun `codes have the requested number of digits`() {
        repeat(100) {
            val code = secrets.numericCode(6)
            assertEquals(6, code.length)
            assertTrue(code.all(Char::isDigit))
        }
    }

    @Test
    fun `tokens are long, url-safe and unique`() {
        val tokens = List(100) { secrets.token() }
        assertTrue(tokens.all { it.length == 43 && it.all { c -> c.isLetterOrDigit() || c == '-' || c == '_' } })
        assertEquals(100, tokens.toSet().size)
    }
}
