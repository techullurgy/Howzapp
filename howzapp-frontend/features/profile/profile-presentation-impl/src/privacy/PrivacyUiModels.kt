package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import androidx.compose.runtime.Immutable
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience
import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacySettings

/** A part of the profile whose audience can be chosen. */
enum class PrivacyPart(val label: String) {
    LAST_SEEN("Last seen and online"),
    PROFILE_PHOTO("Profile photo"),
    ABOUT("About"),
}

internal fun PrivacySettings.audienceOf(part: PrivacyPart): PrivacyAudience = when (part) {
    PrivacyPart.LAST_SEEN -> lastSeen
    PrivacyPart.PROFILE_PHOTO -> profilePhoto
    PrivacyPart.ABOUT -> about
}

internal fun PrivacySettings.with(part: PrivacyPart, audience: PrivacyAudience): PrivacySettings = when (part) {
    PrivacyPart.LAST_SEEN -> copy(lastSeen = audience)
    PrivacyPart.PROFILE_PHOTO -> copy(profilePhoto = audience)
    PrivacyPart.ABOUT -> copy(about = audience)
}

/** The privacy screen: the stored settings, the part whose audience picker is open, and the save state. */
@Immutable
data class PrivacyUiState(
    val settings: PrivacySettings = PrivacySettings.DEFAULT,
    val editing: PrivacyPart? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
)
