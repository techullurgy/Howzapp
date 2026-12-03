package com.techullurgy.howzapp.feature.auth.domain.impl

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal val Phone: PhoneNumber = PhoneNumber.parse("+91", "98765 43210")!!

/** [AuthRepository] that records each call in order. */
internal class FakeAuthRepository : AuthRepository {
    val state = MutableStateFlow<AuthState>(AuthState.SignedOut)
    val calls = mutableListOf<String>()
    var requestResult: RequestCodeResult = RequestCodeResult.CodeSent(30)
    var verifyResult: VerifyCodeResult = VerifyCodeResult.SignedIn(isNewUser = false)

    override fun observeAuthState(): Flow<AuthState> = state
    override suspend fun requestCode(phone: PhoneNumber): RequestCodeResult {
        calls += "requestCode:${phone.e164}"
        return requestResult
    }
    override suspend fun verifyCode(phone: PhoneNumber, code: String): VerifyCodeResult {
        calls += "verifyCode:${phone.e164}:$code"
        return verifyResult
    }
    override suspend fun revokeSession() { calls += "revokeSession" }
    override suspend fun clearSession() {
        calls += "clearSession"
        state.value = AuthState.SignedOut
    }
    override suspend fun wipeUserData() { calls += "wipeUserData" }
    override suspend fun setProfileSetupPending(pending: Boolean) { calls += "setProfileSetupPending:$pending" }
}
