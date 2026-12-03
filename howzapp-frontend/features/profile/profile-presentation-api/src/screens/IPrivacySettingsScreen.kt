package com.techullurgy.howzapp.feature.profile.presentation.api.screens

import androidx.compose.runtime.Composable

interface IPrivacySettingsScreen {
    @Composable operator fun invoke(onBack: () -> Unit)
}
