package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.repositories.ProfileRepository
import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObservePrivacySettingsUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObservePrivacySettingsUseCase(
    @Provided private val profileRepository: ProfileRepository,
) : ObservePrivacySettingsUseCase {
    override fun invoke(): Flow<PrivacySettings> = profileRepository.observePrivacySettings()
}
