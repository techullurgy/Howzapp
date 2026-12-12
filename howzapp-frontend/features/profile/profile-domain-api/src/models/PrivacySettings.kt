package com.techullurgy.howzapp.feature.profile.domain.api.models

/** Who may see a part of the signed-in user's profile. */
enum class PrivacyAudience { EVERYONE, CONTACTS, NOBODY }

/** The signed-in user's privacy settings: who sees their last seen, profile photo and about. */
data class PrivacySettings(
    val lastSeen: PrivacyAudience = PrivacyAudience.EVERYONE,
    val profilePhoto: PrivacyAudience = PrivacyAudience.EVERYONE,
    val about: PrivacyAudience = PrivacyAudience.EVERYONE,
) {
    companion object {
        /** Until the server's settings are loaded. */
        val DEFAULT = PrivacySettings()
    }
}
