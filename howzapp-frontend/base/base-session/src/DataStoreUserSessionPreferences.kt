package com.techullurgy.howzapp.base.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Singleton

/**
 * The signed-in session, kept in a Preferences DataStore file so it survives restarts. Signed in
 * only while all three values are stored; [setAuthInfo] with null signs out (removes them and the profile-setup flag).
 */
@Singleton(binds = [UserSessionPreferences::class])
internal class DataStoreUserSessionPreferences(
    private val dataStore: DataStore<Preferences>,
) : UserSessionPreferences {

    override fun observeAuthInfo(): Flow<AuthInfo?> =
        dataStore.data
            .map { preferences ->
                val id = preferences[USER_ID] ?: return@map null
                val accessToken = preferences[ACCESS_TOKEN] ?: return@map null
                val refreshToken = preferences[REFRESH_TOKEN] ?: return@map null
                AuthInfo(id = id, accessToken = accessToken, refreshToken = refreshToken)
            }
            .distinctUntilChanged()

    override suspend fun setAuthInfo(authInfo: AuthInfo?) {
        dataStore.edit { preferences ->
            if (authInfo == null) {
                preferences -= USER_ID
                preferences -= ACCESS_TOKEN
                preferences -= REFRESH_TOKEN
                preferences -= PROFILE_SETUP_PENDING
            } else {
                preferences[USER_ID] = authInfo.id
                preferences[ACCESS_TOKEN] = authInfo.accessToken
                preferences[REFRESH_TOKEN] = authInfo.refreshToken
            }
        }
    }

    override fun observeProfileSetupPending(): Flow<Boolean> =
        dataStore.data
            .map { it[PROFILE_SETUP_PENDING] ?: false }
            .distinctUntilChanged()

    override suspend fun setProfileSetupPending(pending: Boolean) {
        dataStore.edit { preferences ->
            if (pending) preferences[PROFILE_SETUP_PENDING] = true else preferences -= PROFILE_SETUP_PENDING
        }
    }

    private companion object {
        val USER_ID = stringPreferencesKey("user_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val PROFILE_SETUP_PENDING = booleanPreferencesKey("profile_setup_pending")
    }
}
