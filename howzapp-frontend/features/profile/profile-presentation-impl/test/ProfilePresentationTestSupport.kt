package com.techullurgy.howzapp.feature.profile.presentation.impl

import com.techullurgy.howzapp.feature.auth.domain.api.usecases.CompleteProfileSetupUseCase
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.SignOutUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObserveOwnProfileUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObservePrivacySettingsUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RefreshPrivacySettingsUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RemoveAvatarUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateAvatarUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdatePrivacySettingsUseCase
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateProfileUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal fun owner(name: String? = "Alice", about: String? = "Hi", avatarUrl: String? = null) = User(
    userId = UserId("me"),
    profileUrl = avatarUrl,
    userExistType = UserExistType.OWNER,
    contact = "+919876543210",
    name = name,
    onlineStatus = UserOnlineStatus.None,
    about = about,
)

/** Fakes of every use case the profile screens use; results are settable, calls are recorded. */
internal class FakeProfile(initialOwner: User? = owner()) :
    ObserveOwnProfileUseCase, UpdateProfileUseCase, UpdateAvatarUseCase, UpdatePrivacySettingsUseCase {

    val ownerFlow = MutableStateFlow(initialOwner)
    val privacy = MutableStateFlow(PrivacySettings.DEFAULT)
    var saveResult: SaveResult = SaveResult.Saved
    /** When set, saves wait for it (to observe the "saving" state). */
    var gate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    override fun invoke(): Flow<User?> = ownerFlow

    override suspend fun invoke(displayName: String?, about: String?): SaveResult {
        calls += "profile($displayName,$about)"
        gate?.await()
        return saveResult
    }

    override suspend fun invoke(fileIdentifier: String): SaveResult {
        calls += "avatar($fileIdentifier)"
        gate?.await()
        return saveResult
    }

    val removeAvatar = object : RemoveAvatarUseCase {
        override suspend fun invoke(): SaveResult {
            calls += "removeAvatar"
            return saveResult
        }
    }

    val observePrivacy = object : ObservePrivacySettingsUseCase {
        override fun invoke(): Flow<PrivacySettings> = privacy
    }

    val refreshPrivacy = object : RefreshPrivacySettingsUseCase {
        override suspend fun invoke() {
            calls += "refreshPrivacy"
        }
    }

    override suspend fun invoke(settings: PrivacySettings): SaveResult {
        calls += "privacy"
        gate?.await()
        if (saveResult == SaveResult.Saved) privacy.value = settings
        return saveResult
    }

    val signOut = object : SignOutUseCase {
        override suspend fun invoke() {
            calls += "signOut"
            gate?.await()
        }
    }

    val completeSetup = object : CompleteProfileSetupUseCase {
        override suspend fun invoke() {
            calls += "completeSetup"
        }
    }
}
