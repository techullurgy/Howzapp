package com.techullurgy.howzapp.server.auth.domain.fakes

import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.RefreshToken
import com.techullurgy.howzapp.server.auth.domain.model.SignInChallenge
import com.techullurgy.howzapp.server.auth.domain.port.AccessTokenIssuer
import com.techullurgy.howzapp.server.auth.domain.port.AccountRepository
import com.techullurgy.howzapp.server.auth.domain.port.AuthEventPublisher
import com.techullurgy.howzapp.server.auth.domain.port.RefreshTokenRepository
import com.techullurgy.howzapp.server.auth.domain.port.SecretGenerator
import com.techullurgy.howzapp.server.auth.domain.port.SignInChallengeRepository
import com.techullurgy.howzapp.server.auth.domain.port.SignInCodeSender
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration) {
        instant += by
    }
}

class SequentialIds(private val prefix: String = "id") : IdGenerator {
    private var next = 0
    override fun newId(): String = "$prefix-${++next}"
}

class ScriptedSecrets : SecretGenerator {
    val codes = ArrayDeque(listOf("123456", "654321", "111111", "222222"))
    private var tokens = 0
    override fun numericCode(length: Int): String = codes.removeFirst().take(length)
    override fun token(): String = "refresh-${++tokens}"
}

class InMemoryChallenges : SignInChallengeRepository {
    val byPhone = mutableMapOf<PhoneNumber, SignInChallenge>()
    override suspend fun find(phone: PhoneNumber) = byPhone[phone]
    override suspend fun save(challenge: SignInChallenge) {
        byPhone[challenge.phone] = challenge
    }
    override suspend fun recordFailedAttempt(phone: PhoneNumber): Int {
        val current = byPhone[phone] ?: return 0
        return (current.failedAttempts + 1).also { byPhone[phone] = current.copy(failedAttempts = it) }
    }
    override suspend fun delete(phone: PhoneNumber) {
        byPhone.remove(phone)
    }
}

class InMemoryAccounts : AccountRepository {
    val byPhone = mutableMapOf<PhoneNumber, Account>()
    /** Simulates another sign-in creating the account between our find and create. */
    var concurrentWinner: Account? = null
    override suspend fun findByPhone(phone: PhoneNumber) = byPhone[phone]
    override suspend fun findById(userId: UserId) = byPhone.values.firstOrNull { it.userId == userId }
    override suspend fun create(account: Account): Account {
        concurrentWinner?.let { byPhone[it.phone] = it }
        return byPhone.getOrPut(account.phone) { account }
    }
}

class InMemoryRefreshTokens : RefreshTokenRepository {
    val byHash = linkedMapOf<String, RefreshToken>()
    override suspend fun insert(token: RefreshToken) {
        byHash[token.tokenHash] = token
    }
    override suspend fun findByHash(tokenHash: String) = byHash[tokenHash]
    override suspend fun markUsed(tokenHash: String, at: Instant): Boolean {
        val token = byHash[tokenHash] ?: return false
        if (token.usedAt != null || token.revoked) return false
        byHash[tokenHash] = token.copy(usedAt = at)
        return true
    }
    override suspend fun revokeFamily(familyId: String) {
        byHash.replaceAll { _, token -> if (token.familyId == familyId) token.copy(revoked = true) else token }
    }
}

class RecordingCodeSender : SignInCodeSender {
    val sent = mutableListOf<Pair<PhoneNumber, String>>()
    override suspend fun send(phone: PhoneNumber, code: String) {
        sent += phone to code
    }
}

class RecordingEvents : AuthEventPublisher {
    val created = mutableListOf<Account>()
    override suspend fun accountCreated(account: Account) {
        created += account
    }
}

/** "access:<user>:<expiresAt epoch s>", so tests can see who and how long. */
val FakeAccessTokens = AccessTokenIssuer { account: Account, _, expiresAt -> "access:${account.userId.value}:${expiresAt.epochSecond}" }
