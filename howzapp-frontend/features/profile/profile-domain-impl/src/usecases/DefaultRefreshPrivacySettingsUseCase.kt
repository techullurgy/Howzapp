package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.RefreshPrivacySettingsUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRefreshPrivacySettingsUseCase(
    @Provided private val profileRepository: ProfileRepository,
) : RefreshPrivacySettingsUseCase {
    override suspend fun invoke() {
        profileRepository.refreshPrivacySettings()
    }
}
