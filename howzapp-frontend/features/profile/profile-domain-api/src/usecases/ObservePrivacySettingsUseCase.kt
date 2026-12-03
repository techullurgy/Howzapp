package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import kotlinx.coroutines.flow.Flow

interface ObservePrivacySettingsUseCase {
    operator fun invoke(): Flow<PrivacySettings>
}
