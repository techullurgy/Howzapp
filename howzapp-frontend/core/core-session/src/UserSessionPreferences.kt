package com.techullurgy.howzapp.core.session

import kotlinx.coroutines.flow.Flow

/**
 * The signed-in session. Signed in ⇔ [observeAuthInfo] emits non-null; written only by the auth feature (and the
 * token refresh in `base/base-network`).
 */
interface UserSessionPreferences {
    fun observeAuthInfo(): Flow<AuthInfo?>

    /** Stores the session; null signs out and also clears [observeProfileSetupPending]. */
    suspend fun setAuthInfo(authInfo: AuthInfo?)

    /** True from signing up (a new account) until the user finished setting up their profile. */
    fun observeProfileSetupPending(): Flow<Boolean>
    suspend fun setProfileSetupPending(pending: Boolean)
}
