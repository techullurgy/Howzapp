package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileException
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.OwnerProfile
import com.techullurgy.howzapp.feature.users.domain.api.usecases.UpdateOwnerUserUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileUseCasesTest {

    private class FakeRepository : ProfileRepository {
        var result: Result<OwnerProfile> = Result.success(OwnerProfile("Alice", "Hi", null))
        var privacyResult: Result<Unit> = Result.success(Unit)
        val calls = mutableListOf<String>()
        val privacy = MutableStateFlow(PrivacySettings.DEFAULT)

        override suspend fun updateProfile(displayName: String?, about: String?) =
            result.also { calls += "profile($displayName,$about)" }
        override suspend fun updateAvatar(fileIdentifier: String) = result.also { calls += "avatar($fileIdentifier)" }
        override suspend fun removeAvatar() = result.also { calls += "removeAvatar" }
        override fun observePrivacySettings(): Flow<PrivacySettings> = privacy
        override suspend fun refreshPrivacySettings() = privacyResult.also { calls += "refresh" }
        override suspend fun updatePrivacySettings(settings: PrivacySettings) =
            privacyResult.also { calls += "privacy"; if (it.isSuccess) privacy.value = settings }
    }

    private class FakeUpdateOwner : UpdateOwnerUserUseCase {
        val stored = mutableListOf<OwnerProfile>()
        override suspend fun invoke(profile: OwnerProfile) {
            stored += profile
        }
    }

    private val repository = FakeRepository()
    private val owner = FakeUpdateOwner()

    @Test
    fun `a saved name is trimmed and stored through the users feature`() = runTest {
        val result = DefaultUpdateProfileUseCase(repository, owner)(displayName = "  Alice ", about = " Hi ")

        assertEquals(SaveResult.Saved, result)
        assertEquals(listOf("profile(Alice,Hi)"), repository.calls)
        assertEquals(listOf(OwnerProfile("Alice", "Hi", null)), owner.stored)
    }

    @Test
    fun `a blank name is refused without a server call`() = runTest {
        val result = DefaultUpdateProfileUseCase(repository, owner)(displayName = "   ")

        assertEquals(SaveResult.Failed(ProfileError.Rejected), result)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `nothing to change is saved without a server call`() = runTest {
        assertEquals(SaveResult.Saved, DefaultUpdateProfileUseCase(repository, owner)())
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `a failed save leaves the owner row unchanged`() = runTest {
        repository.result = Result.failure(ProfileException(ProfileError.NoConnection))

        val result = DefaultUpdateProfileUseCase(repository, owner)(displayName = "Alice")

        assertEquals(SaveResult.Failed(ProfileError.NoConnection), result)
        assertTrue(owner.stored.isEmpty())
    }

    @Test
    fun `an unexpected failure is unknown`() = runTest {
        repository.result = Result.failure(IllegalStateException("boom"))
        assertEquals(SaveResult.Failed(ProfileError.Unknown), DefaultRemoveAvatarUseCase(repository, owner)())
    }

    @Test
    fun `avatar changes store the confirmed profile`() = runTest {
        repository.result = Result.success(OwnerProfile("Alice", null, "https://cdn/a.jpg"))

        assertEquals(SaveResult.Saved, DefaultUpdateAvatarUseCase(repository, owner)("file://a.jpg"))
        assertEquals(SaveResult.Saved, DefaultRemoveAvatarUseCase(repository, owner)())

        assertEquals(listOf("avatar(file://a.jpg)", "removeAvatar"), repository.calls)
        assertEquals(2, owner.stored.size)
    }

    @Test
    fun `privacy settings are saved and failures reported`() = runTest {
        val settings = PrivacySettings(lastSeen = PrivacyAudience.NOBODY)
        val update = DefaultUpdatePrivacySettingsUseCase(repository)

        assertEquals(SaveResult.Saved, update(settings))
        assertEquals(settings, repository.privacy.value)

        repository.privacyResult = Result.failure(ProfileException(ProfileError.Rejected))
        assertEquals(SaveResult.Failed(ProfileError.Rejected), update(PrivacySettings.DEFAULT))
        assertEquals(settings, repository.privacy.value)
    }

    @Test
    fun `refreshing ignores failures`() = runTest {
        repository.privacyResult = Result.failure(ProfileException(ProfileError.NoConnection))
        DefaultRefreshPrivacySettingsUseCase(repository)()
        assertEquals(listOf("refresh"), repository.calls)
    }
}
