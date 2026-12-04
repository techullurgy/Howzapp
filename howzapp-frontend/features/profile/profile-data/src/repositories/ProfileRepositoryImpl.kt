package com.techullurgy.howzapp.feature.profile.data.repositories

import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.feature.profile.data.mappers.toDomain
import com.techullurgy.howzapp.feature.profile.data.mappers.toDto
import com.techullurgy.howzapp.feature.profile.data.mappers.toEntity
import com.techullurgy.howzapp.feature.profile.data.mappers.toOwnerProfile
import com.techullurgy.howzapp.feature.profile.data.mappers.toProfileException
import com.techullurgy.howzapp.feature.profile.data.remote.AvatarUploader
import com.techullurgy.howzapp.feature.profile.data.remote.ProfileApi
import com.techullurgy.howzapp.feature.profile.db.dao.PrivacySettingsDao
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileException
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton(binds = [ProfileRepository::class])
internal class ProfileRepositoryImpl(
    private val profileApi: ProfileApi,
    private val avatarUploader: AvatarUploader,
    @Provided private val privacySettingsDao: PrivacySettingsDao,
) : ProfileRepository {

    override suspend fun updateProfile(displayName: String?, about: String?): Result<OwnerProfile> =
        patch(UpdateProfileRequest(displayName = displayName, about = about))

    override suspend fun updateAvatar(fileIdentifier: String): Result<OwnerProfile> {
        val url = try {
            avatarUploader.upload(fileIdentifier)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return Result.failure(ProfileException(ProfileError.UploadFailed, e))
        }
        return patch(UpdateProfileRequest(avatarUrl = url))
    }

    override suspend fun removeAvatar(): Result<OwnerProfile> = patch(UpdateProfileRequest(removeAvatar = true))

    override fun observePrivacySettings(): Flow<PrivacySettings> =
        privacySettingsDao.observe().map { it?.toDomain() ?: PrivacySettings.DEFAULT }

    override suspend fun refreshPrivacySettings(): Result<Unit> =
        profileApi.getPrivacy()
            .map { privacySettingsDao.upsert(it.toDomain().toEntity()) }
            .mapFailure()

    override suspend fun updatePrivacySettings(settings: PrivacySettings): Result<Unit> =
        profileApi.putPrivacy(settings.toDto())
            .map { privacySettingsDao.upsert(it.toDomain().toEntity()) }
            .mapFailure()

    private suspend fun patch(request: UpdateProfileRequest): Result<OwnerProfile> =
        profileApi.updateProfile(request).map { it.toOwnerProfile() }.mapFailure()

    private fun <T> Result<T>.mapFailure(): Result<T> =
        exceptionOrNull()?.let { Result.failure(it.toProfileException()) } ?: this
}
