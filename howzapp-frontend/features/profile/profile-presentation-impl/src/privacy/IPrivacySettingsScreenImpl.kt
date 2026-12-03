package com.techullurgy.howzapp.feature.profile.presentation.impl.privacy

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.profile.presentation.api.screens.IPrivacySettingsScreen
import org.koin.core.annotation.Factory

@Factory
internal class IPrivacySettingsScreenImpl : IPrivacySettingsScreen {
    @Composable
    override operator fun invoke(onBack: () -> Unit) = PrivacySettingsScreen(onBack)
}
