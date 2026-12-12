package com.techullurgy.howzapp.server.auth.domain.usecase

import com.techullurgy.howzapp.server.auth.domain.ResendTooSoon
import com.techullurgy.howzapp.server.auth.domain.SignInCodeExpired
import com.techullurgy.howzapp.server.auth.domain.TooManyCodeAttempts
import com.techullurgy.howzapp.server.auth.domain.WrongSignInCode
import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.AuthPolicy
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.Session
import com.techullurgy.howzapp.server.auth.domain.model.SignInChallenge
import com.techullurgy.howzapp.server.auth.domain.port.AccountRepository
import com.techullurgy.howzapp.server.auth.domain.port.AuthEventPublisher
import com.techullurgy.howzapp.server.auth.domain.port.SecretGenerator
import com.techullurgy.howzapp.server.auth.domain.port.SignInChallengeRepository
import com.techullurgy.howzapp.server.auth.domain.port.SignInCodeSender
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.DomainException
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration

/** Phone sign-in: send a one-time code, verify it, create the account on the first sign-in. */
@Service
class SignInService(
    private val challenges: SignInChallengeRepository,
    private val accounts: AccountRepository,
    private val codeSender: SignInCodeSender,
    private val events: AuthEventPublisher,
    private val sessions: SessionIssuer,
    private val secrets: SecretGenerator,
    private val ids: IdGenerator,
    private val clock: Clock,
    private val policy: AuthPolicy,
) {

    /** Sends a new code (replacing an earlier one); returns when the next one may be requested. */
    suspend fun requestCode(phone: PhoneNumber): Duration {
        val now = clock.now()
        challenges.find(phone)?.let { previous ->
            val wait = Duration.between(now, previous.sentAt + policy.resendAfter)
            if (!wait.isNegative && !wait.isZero) throw ResendTooSoon(wait.toSeconds().coerceAtLeast(1))
        }
        val code = secrets.numericCode(policy.codeLength)
        challenges.save(SignInChallenge(phone, sha256(code), sentAt = now, expiresAt = now + policy.codeTtl))
        codeSender.send(phone, code)
        return policy.resendAfter
    }

    /**
     * Checks the code and signs in. Wrong code: [WrongSignInCode], and after [AuthPolicy.maxCodeAttempts] wrong codes
     * [TooManyCodeAttempts] (the code is dropped). No or an expired code: [SignInCodeExpired].
     */
    // Domain errors are raised before anything that must be undone, and the changes made before them (counting a
    // wrong code, dropping a used-up code) must stick, so they don't roll the transaction back.
    @Transactional(noRollbackFor = [DomainException::class])
    suspend fun verifyCode(phone: PhoneNumber, code: String): Session {
        val now = clock.now()
        val challenge = challenges.find(phone) ?: throw SignInCodeExpired()
        if (challenge.isExpired(now)) {
            challenges.delete(phone)
            throw SignInCodeExpired()
        }
        if (!sameHash(challenge.codeHash, sha256(code.trim()))) {
            if (challenges.recordFailedAttempt(phone) >= policy.maxCodeAttempts) {
                challenges.delete(phone)
                throw TooManyCodeAttempts()
            }
            throw WrongSignInCode()
        }
        challenges.delete(phone)

        val existing = accounts.findByPhone(phone)
        val newUserId = UserId(ids.newId())
        // create() returns the other account when a concurrent sign-in created it first; only the creator is new.
        val account = existing ?: accounts.create(Account(newUserId, phone, now))
        val isNewUser = existing == null && account.userId == newUserId
        if (isNewUser) events.accountCreated(account)
        return sessions.issue(account, familyId = ids.newId(), now = now, isNewUser = isNewUser)
    }
}
