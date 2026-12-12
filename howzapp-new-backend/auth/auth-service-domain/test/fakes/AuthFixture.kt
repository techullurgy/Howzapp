package com.techullurgy.howzapp.server.auth.domain.fakes

import com.techullurgy.howzapp.server.auth.domain.model.AuthPolicy
import com.techullurgy.howzapp.server.auth.domain.usecase.SessionIssuer
import com.techullurgy.howzapp.server.auth.domain.usecase.SessionService
import com.techullurgy.howzapp.server.auth.domain.usecase.SignInService

/** The auth use cases wired to in-memory fakes. */
class AuthFixture(val policy: AuthPolicy = AuthPolicy()) {
    val clock = MutableClock()
    val ids = SequentialIds()
    val secrets = ScriptedSecrets()
    val challenges = InMemoryChallenges()
    val accounts = InMemoryAccounts()
    val refreshTokens = InMemoryRefreshTokens()
    val sender = RecordingCodeSender()
    val events = RecordingEvents()

    private val issuer = SessionIssuer(refreshTokens, FakeAccessTokens, secrets, policy)
    val signIn = SignInService(challenges, accounts, sender, events, issuer, secrets, ids, clock, policy)
    val sessions = SessionService(refreshTokens, accounts, issuer, clock)
}
