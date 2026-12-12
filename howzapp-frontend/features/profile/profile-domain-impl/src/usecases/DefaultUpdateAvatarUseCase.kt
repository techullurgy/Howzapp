package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdateAvatarUseCase
import com.techullurgy.howzapp.feature.users.domain.api.usecases.UpdateOwnerUserUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultUpdateAvatarUseCase(
    @Provided private val profileRepository: ProfileRepository,
    @Provided private val updateOwnerUserUseCase: UpdateOwnerUserUseCase,
) : UpdateAvatarUseCase {
    override suspend fun invoke(fileIdentifier: String): SaveResult =
        profileRepository.updateAvatar(fileIdentifier).toSaveResult { updateOwnerUserUseCase(it) }
}
