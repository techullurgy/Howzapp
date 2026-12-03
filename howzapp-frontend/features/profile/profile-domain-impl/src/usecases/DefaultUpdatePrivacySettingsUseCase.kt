package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.UpdatePrivacySettingsUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultUpdatePrivacySettingsUseCase(
    @Provided private val profileRepository: ProfileRepository,
) : UpdatePrivacySettingsUseCase {
    override suspend fun invoke(settings: PrivacySettings): SaveResult =
        profileRepository.updatePrivacySettings(settings).toSaveResult()
}
