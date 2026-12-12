package com.techullurgy.howzapp.feature.profile.presentation.impl.settings

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.ISettingsScreen
import org.koin.core.annotation.Factory

@Factory
internal class ISettingsScreenImpl : ISettingsScreen {
    @Composable
    override operator fun invoke(onOpenProfile: () -> Unit, onOpenPrivacy: () -> Unit) =
        SettingsScreen(onOpenProfile, onOpenPrivacy)
}
