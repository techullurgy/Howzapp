package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateProfileUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.UpdateOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultUpdateProfileUseCase(
    @Provided private val profileRepository: ProfileRepository,
    @Provided private val updateOwnerUserUseCase: UpdateOwnerUserUseCase,
) : UpdateProfileUseCase {
    override suspend fun invoke(displayName: String?, about: String?): SaveResult {
        val name = displayName?.trim()
        if (name != null && name.isEmpty()) return SaveResult.Failed(ProfileError.Rejected)
        if (name == null && about == null) return SaveResult.Saved
        return profileRepository.updateProfile(name, about?.trim()).toSaveResult { updateOwnerUserUseCase(it) }
    }
}
