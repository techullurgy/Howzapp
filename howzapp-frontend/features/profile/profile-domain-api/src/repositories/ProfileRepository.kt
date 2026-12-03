package com.techullurgy.howzapp.feature.profile.domain.api.repositories

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import kotlinx.coroutines.flow.Flow

/**
 * The profile feature's server calls and its own stored settings. Failures are [Result.failure] with a
 * `ProfileException`. It never writes user rows: profile edits return the confirmed [OwnerProfile], which the domain
 * hands to the users feature.
 */
interface ProfileRepository {
    /** `PATCH /me/profile` with the non-null fields. */
    suspend fun updateProfile(displayName: String?, about: String?): Result<OwnerProfile>

    /** Uploads the image file ([fileIdentifier], a `PlatformFile` identifier) and sets it as the profile photo. */
    suspend fun updateAvatar(fileIdentifier: String): Result<OwnerProfile>

    suspend fun removeAvatar(): Result<OwnerProfile>

    /** The stored privacy settings ([PrivacySettings.DEFAULT] until loaded). */
    fun observePrivacySettings(): Flow<PrivacySettings>

    /** `GET /me/privacy` into the local store. */
    suspend fun refreshPrivacySettings(): Result<Unit>

    /** `PUT /me/privacy`; stored once the server accepted it. */
    suspend fun updatePrivacySettings(settings: PrivacySettings): Result<Unit>
}
