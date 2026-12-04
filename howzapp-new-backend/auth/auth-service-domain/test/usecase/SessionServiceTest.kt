package com.techullurgy.howzapp.server.auth.domain.usecase

import com.techullurgy.howzapp.server.auth.domain.InvalidRefreshToken
import com.techullurgy.howzapp.server.auth.domain.fakes.AuthFixture
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.Session
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SessionServiceTest {
    private val f = AuthFixture()

    private suspend fun signIn(phone: String = "+15550000001"): Session {
        val number = PhoneNumber.of(phone)
        f.signIn.requestCode(number)
        return f.signIn.verifyCode(number, f.sender.sent.last().second)
    }

    @Test
    fun `refresh rotates the token within the same session`() = runTest {
        val first = signIn()

        val second = f.sessions.refresh(first.refreshToken)

        assertEquals(first.userId, second.userId)
        assertNotEquals(first.refreshToken, second.refreshToken)
        assertFalse(second.isNewUser)
        val tokens = f.refreshTokens.byHash.values.toList()
        assertEquals(1, tokens.map { it.familyId }.distinct().size)
        assertEquals(f.clock.now(), tokens[0].usedAt)
    }

    @Test
    fun `reusing a used refresh token revokes the whole session`() = runTest {
        val first = signIn()
        val second = f.sessions.refresh(first.refreshToken)

        assertThrows<InvalidRefreshToken> { f.sessions.refresh(first.refreshToken) }

        assertTrue(f.refreshTokens.byHash.values.all { it.revoked })
        assertThrows<InvalidRefreshToken> { f.sessions.refresh(second.refreshToken) }
    }

    @Test
    fun `other sessions of the same user survive a revoked one`() = runTest {
        val phoneA = signIn()
        f.clock.advance(Duration.ofSeconds(30))
        val phoneB = signIn()
        f.sessions.refresh(phoneA.refreshToken)
        assertThrows<InvalidRefreshToken> { f.sessions.refresh(phoneA.refreshToken) }

        f.sessions.refresh(phoneB.refreshToken)
    }

    @Test
    fun `an expired refresh token is rejected`() = runTest {
        val session = signIn()
        f.clock.advance(Duration.ofDays(60))

        assertThrows<InvalidRefreshToken> { f.sessions.refresh(session.refreshToken) }
    }

    @Test
    fun `an unknown refresh token is rejected`() = runTest {
        assertThrows<InvalidRefreshToken> { f.sessions.refresh("nope") }
    }

    @Test
    fun `logout ends the session and ignores unknown tokens`() = runTest {
        val session = signIn()

        f.sessions.logout(session.refreshToken)
        f.sessions.logout("unknown")

        assertThrows<InvalidRefreshToken> { f.sessions.refresh(session.refreshToken) }
    }
}
