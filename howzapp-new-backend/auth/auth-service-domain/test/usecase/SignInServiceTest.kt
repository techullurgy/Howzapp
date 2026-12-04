package com.techullurgy.howzapp.server.auth.domain.usecase

import com.techullurgy.howzapp.server.auth.domain.ResendTooSoon
import com.techullurgy.howzapp.server.auth.domain.SignInCodeExpired
import com.techullurgy.howzapp.server.auth.domain.TooManyCodeAttempts
import com.techullurgy.howzapp.server.auth.domain.WrongSignInCode
import com.techullurgy.howzapp.server.auth.domain.fakes.AuthFixture
import com.techullurgy.howzapp.server.auth.domain.model.Account
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.platform.domain.UserId
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignInServiceTest {
    private val phone = PhoneNumber.of("+15550000001")
    private val f = AuthFixture()

    @Test
    fun `requesting a code sends it and stores only its hash`() = runTest {
        val resendAfter = f.signIn.requestCode(phone)

        assertEquals(Duration.ofSeconds(30), resendAfter)
        assertEquals(listOf(phone to "123456"), f.sender.sent)
        val stored = f.challenges.byPhone.getValue(phone)
        assertNotEquals("123456", stored.codeHash)
        assertEquals(f.clock.now() + Duration.ofMinutes(10), stored.expiresAt)
    }

    @Test
    fun `a new code cannot be requested before the resend delay`() = runTest {
        f.signIn.requestCode(phone)
        f.clock.advance(Duration.ofSeconds(10))

        val error = assertThrows<ResendTooSoon> { f.signIn.requestCode(phone) }
        assertEquals("A new code can be requested in 20 s", error.message)

        f.clock.advance(Duration.ofSeconds(20))
        f.signIn.requestCode(phone)
        assertEquals(2, f.sender.sent.size)
    }

    @Test
    fun `the first sign-in creates the account and announces it`() = runTest {
        f.signIn.requestCode(phone)

        val session = f.signIn.verifyCode(phone, " 123456 ")

        assertTrue(session.isNewUser)
        val account = f.accounts.byPhone.getValue(phone)
        assertEquals(account.userId, session.userId)
        assertEquals(listOf(account), f.events.created)
        assertNull(f.challenges.byPhone[phone], "a used code is gone")
        assertEquals("refresh-1", session.refreshToken)
        assertEquals("access:${account.userId.value}:${(f.clock.now() + Duration.ofMinutes(15)).epochSecond}", session.accessToken)
    }

    @Test
    fun `a later sign-in reuses the account`() = runTest {
        val existing = Account(UserId("u-old"), phone, f.clock.now())
        f.accounts.byPhone[phone] = existing
        f.signIn.requestCode(phone)

        val session = f.signIn.verifyCode(phone, "123456")

        assertFalse(session.isNewUser)
        assertEquals(UserId("u-old"), session.userId)
        assertTrue(f.events.created.isEmpty())
    }

    @Test
    fun `losing a race to create the account is not a new user`() = runTest {
        val winner = Account(UserId("u-winner"), phone, f.clock.now())
        f.accounts.concurrentWinner = winner
        f.signIn.requestCode(phone)

        val session = f.signIn.verifyCode(phone, "123456")

        assertEquals(winner.userId, session.userId)
        assertFalse(session.isNewUser)
        assertTrue(f.events.created.isEmpty())
    }

    @Test
    fun `a wrong code is rejected and counted`() = runTest {
        f.signIn.requestCode(phone)

        assertThrows<WrongSignInCode> { f.signIn.verifyCode(phone, "000000") }

        assertEquals(1, f.challenges.byPhone.getValue(phone).failedAttempts)
    }

    @Test
    fun `too many wrong codes drop the code`() = runTest {
        f.signIn.requestCode(phone)
        repeat(4) { assertThrows<WrongSignInCode> { f.signIn.verifyCode(phone, "000000") } }

        assertThrows<TooManyCodeAttempts> { f.signIn.verifyCode(phone, "000000") }

        assertNull(f.challenges.byPhone[phone])
        assertThrows<SignInCodeExpired> { f.signIn.verifyCode(phone, "123456") }
    }

    @Test
    fun `an expired code is rejected and dropped`() = runTest {
        f.signIn.requestCode(phone)
        f.clock.advance(Duration.ofMinutes(10))

        assertThrows<SignInCodeExpired> { f.signIn.verifyCode(phone, "123456") }
        assertNull(f.challenges.byPhone[phone])
    }

    @Test
    fun `verifying without a requested code is treated as expired`() = runTest {
        assertThrows<SignInCodeExpired> { f.signIn.verifyCode(phone, "123456") }
    }

    @Test
    fun `only the latest code is valid`() = runTest {
        f.signIn.requestCode(phone)
        f.clock.advance(Duration.ofSeconds(30))
        f.signIn.requestCode(phone)

        assertThrows<WrongSignInCode> { f.signIn.verifyCode(phone, "123456") }
        f.signIn.verifyCode(phone, "654321")
    }
}
