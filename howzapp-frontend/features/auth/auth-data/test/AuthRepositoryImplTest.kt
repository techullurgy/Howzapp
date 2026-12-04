package com.techullurgy.howzapp.feature.auth.data

import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import com.techullurgy.howzapp.feature.auth.data.remote.AuthApi
import com.techullurgy.howzapp.feature.auth.data.repositories.AuthRepositoryImpl
import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthRepositoryImplTest {

    private val phone = PhoneNumber.parse("+91", "9876543210")!!

    /** Session + database fake that logs the order of writes. */
    private class Store(initial: AuthInfo? = null) : UserSessionPreferences, Database {
        val log = mutableListOf<String>()
        val session = MutableStateFlow(initial)
        val pending = MutableStateFlow(false)
        override fun observeAuthInfo(): Flow<AuthInfo?> = session
        override suspend fun setAuthInfo(authInfo: AuthInfo?) {
            log += "setAuthInfo:${authInfo?.id}"
            session.value = authInfo
            if (authInfo == null) pending.value = false
        }
        override fun observeProfileSetupPending(): Flow<Boolean> = pending
        override suspend fun setProfileSetupPending(pending: Boolean) {
            log += "setProfileSetupPending:$pending"
            this.pending.value = pending
        }
        override suspend fun <R> withWriteTransaction(block: suspend () -> R): R = block()
        override suspend fun <R> withReadTransaction(block: suspend () -> R): R = block()
        override suspend fun clearAll() { log += "clearAll" }
    }

    private class FakeApi : AuthApi {
        var request: Result<SignInCodeResponse> = Result.success(SignInCodeResponse(30))
        var verify: Result<AuthResponse> = Result.success(AuthResponse("me", "acc", "ref"))
        val loggedOut = mutableListOf<String>()
        override suspend fun requestCode(phone: String) = request
        override suspend fun verifyCode(phone: String, code: String) = verify
        override suspend fun logout(refreshToken: String): Result<Unit> {
            loggedOut += refreshToken
            return Result.failure(IOException("offline"))
        }
    }

    private fun repository(store: Store, api: FakeApi = FakeApi()) = AuthRepositoryImpl(store, store, api)

    @Test
    fun `when a code is requested then the resend delay or the mapped error is returned`() = runTest {
        val api = FakeApi()
        val repository = repository(Store(), api)

        assertEquals(RequestCodeResult.CodeSent(30), repository.requestCode(phone))

        api.request = Result.failure(HttpException(400))
        assertEquals(RequestCodeResult.Failed(SignInError.InvalidPhoneNumber), repository.requestCode(phone))
        api.request = Result.failure(HttpException(429))
        assertEquals(RequestCodeResult.Failed(SignInError.TooManyAttempts), repository.requestCode(phone))
        api.request = Result.failure(IOException("offline"))
        assertEquals(RequestCodeResult.Failed(SignInError.NoConnection), repository.requestCode(phone))
        api.request = Result.failure(HttpException(500))
        assertEquals(RequestCodeResult.Failed(SignInError.Unknown), repository.requestCode(phone))
    }

    @Test
    fun `when an existing user verifies then old data is wiped before the session is stored`() = runTest {
        val store = Store()

        val result = repository(store).verifyCode(phone, "123456")

        assertEquals(VerifyCodeResult.SignedIn(isNewUser = false), result)
        assertEquals(listOf("clearAll", "setAuthInfo:me"), store.log)
        assertEquals(AuthState.SignedIn("me", profileSetupPending = false), repository(store).observeAuthState().first())
    }

    @Test
    fun `when a new user verifies then the profile setup is pending before the session appears`() = runTest {
        val store = Store()
        val api = FakeApi().apply { verify = Result.success(AuthResponse("new", "acc", "ref", isNewUser = true)) }

        assertEquals(VerifyCodeResult.SignedIn(isNewUser = true), repository(store, api).verifyCode(phone, "123456"))

        assertEquals(listOf("clearAll", "setProfileSetupPending:true", "setAuthInfo:new"), store.log)
        assertEquals(AuthState.SignedIn("new", profileSetupPending = true), repository(store).observeAuthState().first())
    }

    @Test
    fun `when verification fails then nothing is stored and the error is mapped`() = runTest {
        val store = Store()
        val api = FakeApi()
        val repository = repository(store, api)

        api.verify = Result.failure(HttpException(401))
        assertEquals(VerifyCodeResult.Failed(SignInError.WrongCode), repository.verifyCode(phone, "000000"))
        api.verify = Result.failure(HttpException(410))
        assertEquals(VerifyCodeResult.Failed(SignInError.CodeExpired), repository.verifyCode(phone, "000000"))

        assertEquals(emptyList(), store.log)
        assertEquals(AuthState.SignedOut, repository.observeAuthState().first())
    }

    @Test
    fun `when the session is revoked then logout gets the refresh token and a failure is ignored`() = runTest {
        val api = FakeApi()
        val repository = repository(Store(AuthInfo("me", "acc", "ref")), api)

        repository.revokeSession()

        assertEquals(listOf("ref"), api.loggedOut)
    }

    @Test
    fun `when signed out already then revoking calls nothing`() = runTest {
        val api = FakeApi()

        repository(Store(), api).revokeSession()

        assertEquals(emptyList(), api.loggedOut)
    }

    @Test
    fun `when the session is cleared then the state is signed out`() = runTest {
        val store = Store(AuthInfo("me", "acc", "ref"))
        val repository = repository(store)

        repository.clearSession()

        assertNull(store.session.value)
        assertEquals(AuthState.SignedOut, repository.observeAuthState().first())
    }
}
