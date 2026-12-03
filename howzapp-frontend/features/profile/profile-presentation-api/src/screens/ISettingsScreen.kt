package com.techullurgy.howzapp.feature.profile.presentation.api.screens

import androidx.compose.runtime.Composable

interface ISettingsScreen {
    /** The Settings tab. Signing out needs no callback: the app shell reacts to the ended session. */
    @Composable operator fun invoke(onOpenProfile: () -> Unit, onOpenPrivacy: () -> Unit)
}
