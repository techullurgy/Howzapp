package com.techullurgy.howzapp.feature.profile.data.repositories

import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.profile.data.remote.AvatarUploader
import com.techullurgy.howzapp.feature.profile.data.remote.ProfileApi
import com.techullurgy.howzapp.feature.profile.db.dao.PrivacySettingsDao
import com.techullurgy.howzapp.feature.profile.db.entities.PrivacySettingsEntity
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileException
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileRepositoryImplTest {

    private class FakeApi : ProfileApi {
        val profileRequests = mutableListOf<UpdateProfileRequest>()
        var profileResult: Result<UserDto> = Result.success(UserDto("me", "+91", "Alice", "https://cdn/a.jpg", "Hi"))
        var privacyResult: Result<PrivacySettingsDto> = Result.success(
            PrivacySettingsDto(PrivacyAudienceDto.NOBODY, PrivacyAudienceDto.CONTACTS, PrivacyAudienceDto.EVERYONE)
        )
        val putPrivacy = mutableListOf<PrivacySettingsDto>()

        override suspend fun updateProfile(request: UpdateProfileRequest) = profileResult.also { profileRequests += request }
        override suspend fun getPrivacy() = privacyResult
        override suspend fun putPrivacy(settings: PrivacySettingsDto) = privacyResult.also { putPrivacy += settings }
    }

    private class FakeUploader(var fail: Boolean = false) : AvatarUploader {
        override suspend fun upload(fileIdentifier: String): String =
            if (fail) throw IOException("offline") else "https://cdn/$fileIdentifier"
    }

    private class FakeDao : PrivacySettingsDao {
        val row = MutableStateFlow<PrivacySettingsEntity?>(null)
        override suspend fun upsert(settings: PrivacySettingsEntity) {
            row.value = settings
        }
        override fun observe(): Flow<PrivacySettingsEntity?> = row
    }

    private val api = FakeApi()
    private val uploader = FakeUploader()
    private val dao = FakeDao()
    private val repository = ProfileRepositoryImpl(api, uploader, dao)

    private fun Result<*>.error() = (exceptionOrNull() as ProfileException).error

    @Test
    fun `a profile update patches only the given fields and returns the confirmed profile`() = runTest {
        val result = repository.updateProfile(displayName = "Alice", about = null)

        assertEquals(listOf(UpdateProfileRequest(displayName = "Alice")), api.profileRequests)
        assertEquals(OwnerProfile("Alice", "Hi", "https://cdn/a.jpg"), result.getOrThrow())
    }

    @Test
    fun `the avatar is uploaded then its url is patched`() = runTest {
        repository.updateAvatar("a.jpg")
        repository.removeAvatar()

        assertEquals(
            listOf(UpdateProfileRequest(avatarUrl = "https://cdn/a.jpg"), UpdateProfileRequest(removeAvatar = true)),
            api.profileRequests
        )
    }

    @Test
    fun `a failed upload does not patch`() = runTest {
        uploader.fail = true

        val result = repository.updateAvatar("a.jpg")

        assertEquals(ProfileError.UploadFailed, result.error())
        assertTrue(api.profileRequests.isEmpty())
    }

    @Test
    fun `network failures map to profile errors`() = runTest {
        api.profileResult = Result.failure(IOException("offline"))
        assertEquals(ProfileError.NoConnection, repository.updateProfile("A", null).error())

        api.profileResult = Result.failure(HttpException(422))
        assertEquals(ProfileError.Rejected, repository.updateProfile("A", null).error())

        api.profileResult = Result.failure(HttpException(503))
        assertEquals(ProfileError.Unknown, repository.updateProfile("A", null).error())
    }

    @Test
    fun `privacy settings default until loaded then come from the server`() = runTest {
        assertEquals(PrivacySettings.DEFAULT, repository.observePrivacySettings().first())

        repository.refreshPrivacySettings().getOrThrow()

        assertEquals(
            PrivacySettings(PrivacyAudience.NOBODY, PrivacyAudience.CONTACTS, PrivacyAudience.EVERYONE),
            repository.observePrivacySettings().first()
        )
    }

    @Test
    fun `privacy changes are stored only once the server accepted them`() = runTest {
        api.privacyResult = Result.failure(HttpException(400))

        val result = repository.updatePrivacySettings(PrivacySettings(lastSeen = PrivacyAudience.NOBODY))

        assertEquals(ProfileError.Rejected, result.error())
        assertEquals(null, dao.row.value)
        assertEquals(PrivacyAudienceDto.NOBODY, api.putPrivacy.single().lastSeen)
    }
}
