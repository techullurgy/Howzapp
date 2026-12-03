package com.techullurgy.howzapp.feature.profile.domain.api.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult

/** Saves the privacy settings: server first, stored once accepted. */
interface UpdatePrivacySettingsUseCase {
    suspend operator fun invoke(settings: PrivacySettings): SaveResult
}
