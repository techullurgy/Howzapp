package com.techullurgy.howzapp.feature.profile.domain.api.usecases

/** Loads the privacy settings from the server (when the privacy screen opens); failures keep the stored ones. */
interface RefreshPrivacySettingsUseCase {
    suspend operator fun invoke()
}
