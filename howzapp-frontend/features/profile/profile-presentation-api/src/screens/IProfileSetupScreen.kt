package com.techullurgy.howzapp.feature.profile.presentation.api.screens

import androidx.compose.runtime.Composable

interface IProfileSetupScreen {
    /**
     * The new user's profile setup (name and photo), shown by the app shell right after sign-up. Finishing it marks the
     * setup done (auth's `CompleteProfileSetupUseCase`), and the app shell moves on to the tabs.
     */
    @Composable operator fun invoke()
}
