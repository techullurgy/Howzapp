package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RemoveAvatarUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.UpdateOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRemoveAvatarUseCase(
    @Provided private val profileRepository: ProfileRepository,
    @Provided private val updateOwnerUserUseCase: UpdateOwnerUserUseCase,
) : RemoveAvatarUseCase {
    override suspend fun invoke(): SaveResult =
        profileRepository.removeAvatar().toSaveResult { updateOwnerUserUseCase(it) }
}
