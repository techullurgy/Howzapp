package com.techullurgy.howzapp.feature.auth.domain.api.repositories

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import kotlinx.coroutines.flow.Flow

/** The session (stored in `core/core-session`) and the auth API. */
interface AuthRepository {
    fun observeAuthState(): Flow<AuthState>

    suspend fun requestCode(phone: PhoneNumber): RequestCodeResult

    /**
     * Verifies [code]; on success wipes any local data left from an earlier session, then stores the new session
     * (and, for a new account, marks the profile setup as pending).
     */
    suspend fun verifyCode(phone: PhoneNumber, code: String): VerifyCodeResult

    /** Revokes the refresh token on the server, best-effort (signing out works offline too). */
    suspend fun revokeSession()

    /** Removes the stored session; the app returns to the sign-in screen. */
    suspend fun clearSession()

    /** Deletes the signed-in user's local data (every table). */
    suspend fun wipeUserData()

    suspend fun setProfileSetupPending(pending: Boolean)
}
