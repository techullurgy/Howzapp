package com.techullurgy.howzapp.feature.auth.data.repositories

import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import com.techullurgy.howzapp.feature.auth.data.remote.AuthApi
import com.techullurgy.howzapp.feature.auth.data.remote.toSignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [AuthRepository::class])
internal class AuthRepositoryImpl(
    @Provided private val sessionPreferences: UserSessionPreferences,
    @Provided private val database: Database,
    private val authApi: AuthApi,
) : AuthRepository {

    override fun observeAuthState(): Flow<AuthState> =
        combine(sessionPreferences.observeAuthInfo(), sessionPreferences.observeProfileSetupPending()) { session, pending ->
            if (session == null) AuthState.SignedOut else AuthState.SignedIn(session.id, profileSetupPending = pending)
        }.distinctUntilChanged()

    override suspend fun requestCode(phone: PhoneNumber): RequestCodeResult =
        authApi.requestCode(phone.e164).fold(
            onSuccess = { RequestCodeResult.CodeSent(it.resendAfterSeconds) },
            onFailure = { RequestCodeResult.Failed(it.toSignInError()) }
        )

    override suspend fun verifyCode(phone: PhoneNumber, code: String): VerifyCodeResult =
        authApi.verifyCode(phone.e164, code).fold(
            onSuccess = { response ->
                // Data left by an earlier session (e.g. a crash before its wipe) must not reach this user.
                database.clearAll()
                if (response.isNewUser) sessionPreferences.setProfileSetupPending(true)
                sessionPreferences.setAuthInfo(
                    AuthInfo(id = response.userId, accessToken = response.accessToken, refreshToken = response.refreshToken)
                )
                VerifyCodeResult.SignedIn(isNewUser = response.isNewUser)
            },
            onFailure = { VerifyCodeResult.Failed(it.toSignInError()) }
        )

    override suspend fun revokeSession() {
        val session = sessionPreferences.observeAuthInfo().first() ?: return
        authApi.logout(session.refreshToken)
    }

    override suspend fun clearSession() = sessionPreferences.setAuthInfo(null)

    override suspend fun wipeUserData() = database.clearAll()

    override suspend fun setProfileSetupPending(pending: Boolean) = sessionPreferences.setProfileSetupPending(pending)
}
