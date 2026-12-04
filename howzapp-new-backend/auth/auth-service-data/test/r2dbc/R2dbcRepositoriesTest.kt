package com.techullurgy.howzapp.server.auth.data.r2dbc

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.RefreshToken
import com.techullurgy.howzapp.server.auth.domain.model.SignInChallenge
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.r2dbc.core.DatabaseClient
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class R2dbcRepositoriesTest {
    private val phone = PhoneNumber.of("+15550000001")
    private val now = Instant.parse("2026-01-01T10:00:00Z")

    private fun withDb(block: suspend (DatabaseClient) -> Unit) = runTest { block(TestDatabase.create("db/migration/V1__auth_schema.sql")) }

    @Test
    fun `accounts are found by phone and creation keeps the first account`() = withDb { db ->
        val accounts = R2dbcAccountRepository(db)
        assertNull(accounts.findByPhone(phone))

        val first = accounts.create(Account(UserId("u1"), phone, now))
        val second = accounts.create(Account(UserId("u2"), phone, now.plusSeconds(1)))

        assertEquals(Account(UserId("u1"), phone, now), first)
        assertEquals(first, second)
        assertEquals(first, accounts.findByPhone(phone))
        assertEquals(first, accounts.findById(UserId("u1")))
        assertNull(accounts.findById(UserId("u2")))
    }

    @Test
    fun `a challenge is saved, replaced, counted and deleted`() = withDb { db ->
        val challenges = R2dbcSignInChallengeRepository(db)
        val challenge = SignInChallenge(phone, "hash-1", now, now + Duration.ofMinutes(10))

        challenges.save(challenge)
        assertEquals(challenge, challenges.find(phone))
        assertEquals(1, challenges.recordFailedAttempt(phone))
        assertEquals(2, challenges.recordFailedAttempt(phone))

        val replacement = SignInChallenge(phone, "hash-2", now.plusSeconds(30), now + Duration.ofMinutes(11))
        challenges.save(replacement)
        assertEquals(replacement, challenges.find(phone), "a new code resets the attempts")

        challenges.delete(phone)
        assertNull(challenges.find(phone))
        assertEquals(0, challenges.recordFailedAttempt(phone))
    }

    @Test
    fun `a refresh token can be used once and families are revoked together`() = withDb { db ->
        R2dbcAccountRepository(db).create(Account(UserId("u1"), phone, now))
        val tokens = R2dbcRefreshTokenRepository(db)
        val first = RefreshToken("h1", "family-a", UserId("u1"), now, now + Duration.ofDays(60))
        val second = first.copy(tokenHash = "h2")
        val otherSession = first.copy(tokenHash = "h3", familyId = "family-b")
        listOf(first, second, otherSession).forEach { tokens.insert(it) }

        assertEquals(first, tokens.findByHash("h1"))
        assertTrue(tokens.markUsed("h1", now.plusSeconds(5)))
        assertFalse(tokens.markUsed("h1", now.plusSeconds(6)), "a token is used only once")
        assertEquals(now.plusSeconds(5), tokens.findByHash("h1")?.usedAt)

        tokens.revokeFamily("family-a")
        assertTrue(tokens.findByHash("h2")!!.revoked)
        assertFalse(tokens.markUsed("h2", now), "a revoked token cannot be used")
        assertFalse(tokens.findByHash("h3")!!.revoked, "other sessions are untouched")
        assertNull(tokens.findByHash("missing"))
    }
}
