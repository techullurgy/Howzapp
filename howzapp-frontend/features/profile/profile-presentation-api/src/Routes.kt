package com.techullurgy.howzapp.feature.profile.presentation.api

import com.techullurgy.howzapp.core.navigation.AppNavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface ProfileRoute : AppNavKey {

    /** The Settings tab: own profile summary, privacy, sign out. */
    @Serializable
    data object SettingsRoute : ProfileRoute

    /** Editing the own name, about and photo. */
    @Serializable
    data object EditProfileRoute : ProfileRoute

    /** Who sees last seen, profile photo and about. */
    @Serializable
    data object PrivacyRoute : ProfileRoute
}
