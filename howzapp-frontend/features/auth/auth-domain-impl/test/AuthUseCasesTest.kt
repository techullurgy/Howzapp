package com.techullurgy.howzapp.feature.auth.domain.impl

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.impl.observers.DefaultSessionEndedObserver
import com.techullurgy.howzapp.feature.auth.domain.impl.usecases.DefaultCompleteProfileSetupUseCase
import com.techullurgy.howzapp.feature.auth.domain.impl.usecases.DefaultSignOutUseCase
import com.techullurgy.howzapp.feature.auth.domain.impl.usecases.DefaultVerifySignInCodeUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AuthUseCasesTest {

    @Test
    fun `when a phone number is parsed then separators and a trunk zero are dropped`() {
        assertEquals("+919876543210", PhoneNumber.parse("+91", "098765-43210")?.e164)
        assertEquals("+14155550123", PhoneNumber.parse("1", "(415) 555 0123")?.e164)
        assertEquals("+919876543210", PhoneNumber.parse("91", "98765.43210")?.e164)
    }

    @Test
    fun `when a phone number cannot be valid then it is rejected`() {
        assertNull(PhoneNumber.parse("", "9876543210"), "no country code")
        assertNull(PhoneNumber.parse("+0", "9876543210"), "country code starts with 0")
        assertNull(PhoneNumber.parse("+1234", "9876543"), "country code too long")
        assertNull(PhoneNumber.parse("+91", "123"), "number too short")
        assertNull(PhoneNumber.parse("+91", "98765432101234"), "more than 15 digits")
        assertNull(PhoneNumber.parse("+91", "98765abc10"), "letters")
    }

    @Test
    fun `when the code is not six digits then verification fails without calling the server`() = runTest {
        val repository = FakeAuthRepository()
        val verify = DefaultVerifySignInCodeUseCase(repository)

        assertEquals(VerifyCodeResult.Failed(SignInError.WrongCode), verify(Phone, "12345"))
        assertEquals(VerifyCodeResult.Failed(SignInError.WrongCode), verify(Phone, "12a456"))
        assertEquals(emptyList(), repository.calls)

        assertEquals(VerifyCodeResult.SignedIn(isNewUser = false), verify(Phone, " 123456 "))
        assertEquals(listOf("verifyCode:+919876543210:123456"), repository.calls)
    }

    @Test
    fun `when signing out then the session is revoked before it is removed and the data is wiped last`() = runTest {
        val repository = FakeAuthRepository()

        DefaultSignOutUseCase(repository)()

        assertEquals(listOf("revokeSession", "clearSession", "wipeUserData"), repository.calls)
    }

    @Test
    fun `when the profile setup is completed then it is no longer pending`() = runTest {
        val repository = FakeAuthRepository()

        DefaultCompleteProfileSetupUseCase(repository)()

        assertEquals(listOf("setProfileSetupPending:false"), repository.calls)
    }

    @Test
    fun `when a session ends then the local data is wiped once`() = runTest {
        val repository = FakeAuthRepository()
        repository.state.value = AuthState.SignedIn("me", profileSetupPending = false)
        DefaultSessionEndedObserver(backgroundScope, repository).observe()
        runCurrent()
        assertEquals(emptyList(), repository.calls)

        repository.state.value = AuthState.SignedOut
        runCurrent()

        assertEquals(listOf("wipeUserData"), repository.calls)
    }

    @Test
    fun `when the app starts signed out or only the setup flag changes then nothing is wiped`() = runTest {
        val repository = FakeAuthRepository()
        DefaultSessionEndedObserver(backgroundScope, repository).observe()
        runCurrent()

        repository.state.value = AuthState.SignedIn("me", profileSetupPending = true)
        runCurrent()
        repository.state.value = AuthState.SignedIn("me", profileSetupPending = false)
        runCurrent()

        assertEquals(emptyList(), repository.calls)
    }
}
