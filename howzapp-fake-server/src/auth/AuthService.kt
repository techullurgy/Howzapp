package com.techullurgy.howzapp.fakeserver.auth

import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.fakeserver.FakeServerConfig
import com.techullurgy.howzapp.fakeserver.core.ApiException
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.Ids
import com.techullurgy.howzapp.fakeserver.core.MINUTE_MILLIS
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.core.unauthorized
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.realtime.Delivery
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import com.techullurgy.howzapp.fakeserver.store.AccessTokenRecord
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.store.SignInCodeRecord
import com.techullurgy.howzapp.fakeserver.store.StoreData
import com.techullurgy.howzapp.fakeserver.store.UserRecord
import io.ktor.http.HttpStatusCode
import org.slf4j.LoggerFactory

/**
 * Phone sign-in with a fixed code ([FakeServerConfig.signInCode]; no SMS is sent, the code is logged).
 * Magic codes reach the other answers: `000000` → 410 expired, `999999` → 429 too many attempts.
 * Access tokens expire after [FakeServerConfig.accessTokenTtlMillis]; refresh tokens rotate on every refresh.
 */
class AuthService(
    private val store: FakeStore,
    private val hub: ConnectionHub,
    private val clock: Clock,
    private val config: FakeServerConfig,
    private val seed: SeedData,
) {
    private val log = LoggerFactory.getLogger(AuthService::class.java)

    fun requestCode(phone: String): SignInCodeResponse {
        validatePhone(phone)
        store.tx { signInCodes[phone] = SignInCodeRecord(config.signInCode, clock.now()) }
        log.info("Sign-in code for {}: {}", phone, config.signInCode)
        return SignInCodeResponse(resendAfterSeconds = RESEND_AFTER_SECONDS)
    }

    fun verifyCode(phone: String, code: String): AuthResponse {
        validatePhone(phone)
        when (code) {
            EXPIRED_CODE -> throw ApiException(HttpStatusCode.Gone, "The code has expired")
            TOO_MANY_CODE -> throw ApiException(HttpStatusCode.TooManyRequests, "Too many attempts")
        }
        val (response, deliveries) = store.tx {
            val pending = signInCodes[phone]
            if (pending != null && clock.now() - pending.requestedAt > CODE_TTL_MILLIS) {
                signInCodes.remove(phone)
                throw ApiException(HttpStatusCode.Gone, "The code has expired")
            }
            if (code != config.signInCode) {
                if (pending != null && ++pending.failedAttempts >= MAX_ATTEMPTS) {
                    throw ApiException(HttpStatusCode.TooManyRequests, "Too many attempts")
                }
                unauthorized("Wrong code")
            }
            signInCodes.remove(phone)

            val existing = userByPhone(phone)
            val deliveries = mutableListOf<Delivery>()
            val user = existing ?: createUser(phone, deliveries)
            AuthResponse(
                userId = user.userId,
                accessToken = issueAccessToken(user.userId),
                refreshToken = issueRefreshToken(user.userId),
                isNewUser = existing == null,
            ) to deliveries
        }
        hub.dispatch(deliveries)
        return response
    }

    fun refresh(refreshToken: String): AuthResponse = store.tx {
        val userId = refreshTokens.remove(refreshToken)?.takeIf { it in users } ?: unauthorized("Invalid refresh token")
        AuthResponse(userId, issueAccessToken(userId), issueRefreshToken(userId))
    }

    fun logout(refreshToken: String) {
        store.tx { refreshTokens.remove(refreshToken) }
    }

    /** The user behind an `Authorization: Bearer` token, or null. */
    fun authenticate(token: String): String? {
        if (config.allowDevTokens && token.startsWith(DEV_TOKEN_PREFIX)) {
            val userId = token.removePrefix(DEV_TOKEN_PREFIX)
            return store.tx { userId.takeIf { it in users } }
        }
        return store.tx {
            val record = accessTokens[token] ?: return@tx null
            if (record.expiresAt <= clock.now() || record.userId !in users) {
                accessTokens.remove(token)
                null
            } else record.userId
        }
    }

    /** Fake-only (`/dev/token`): a full session for [userId] without a code. */
    fun issueSession(userId: String): AuthResponse = store.tx {
        user(userId)
        AuthResponse(userId, issueAccessToken(userId), issueRefreshToken(userId))
    }

    private fun StoreData.issueAccessToken(userId: String): String =
        Ids.token().also { accessTokens[it] = AccessTokenRecord(userId, clock.now() + config.accessTokenTtlMillis) }

    private fun StoreData.issueRefreshToken(userId: String): String =
        Ids.token().also { refreshTokens[it] = userId }

    /**
     * A new account starts with every seeded user as a (mutual) contact and a welcome chat, so a fresh sign-in
     * still sees the fake data.
     */
    private fun StoreData.createUser(phone: String, deliveries: MutableList<Delivery>): UserRecord {
        val user = UserRecord(userId = Ids.new("u"), phone = phone, displayName = null, avatarUrl = null, about = null)
        addUser(user)
        seed.onboard(this, user, clock.now())
        user.contacts.forEach { deliveries += Delivery(it, UserServerEvents.ContactsSyncTrigger) }
        log.info("Created user {} for {}", user.userId, phone)
        return user
    }

    private fun validatePhone(phone: String) {
        if (!E164.matches(phone)) badRequest("Phone must be in E.164 form, e.g. +15550000000")
    }

    companion object {
        const val DEV_TOKEN_PREFIX = "dev-"
        const val EXPIRED_CODE = "000000"
        const val TOO_MANY_CODE = "999999"
        const val RESEND_AFTER_SECONDS = 30
        const val MAX_ATTEMPTS = 5
        const val CODE_TTL_MILLIS = 10 * MINUTE_MILLIS
        private val E164 = Regex("^\\+[1-9]\\d{6,14}$")
    }
}
