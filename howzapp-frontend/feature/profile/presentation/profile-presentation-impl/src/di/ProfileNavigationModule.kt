package com.techullurgy.howzapp.feature.profile.presentation.impl.di

import com.techullurgy.howzapp.core.navigation.LocalAppNavigator
import com.techullurgy.howzapp.core.navigation.TopLevelDestination
import com.techullurgy.howzapp.feature.profile.presentation.api.ProfileRoute
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IEditProfileScreen
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IPrivacySettingsScreen
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.ISettingsScreen
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val profileNavigationModule = module {
    // The Settings tab.
    navigation<ProfileRoute.SettingsRoute>(metadata = TopLevelDestination.applyAsDestination()) {
        val navigator = LocalAppNavigator.current
        get<ISettingsScreen>().invoke(
            onOpenProfile = { navigator.navigate(ProfileRoute.EditProfileRoute) },
            onOpenPrivacy = { navigator.navigate(ProfileRoute.PrivacyRoute) },
        )
    }
    navigation<ProfileRoute.EditProfileRoute> {
        val navigator = LocalAppNavigator.current
        get<IEditProfileScreen>().invoke(onBack = navigator::goBack)
    }
    navigation<ProfileRoute.PrivacyRoute> {
        val navigator = LocalAppNavigator.current
        get<IPrivacySettingsScreen>().invoke(onBack = navigator::goBack)
    }
}
