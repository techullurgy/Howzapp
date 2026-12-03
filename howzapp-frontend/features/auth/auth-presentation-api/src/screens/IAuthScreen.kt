package com.techullurgy.howzapp.feature.auth.presentation.api.screens

import androidx.compose.runtime.Composable

interface IAuthScreen {
    /**
     * The sign-in flow (phone number, then the one-time code). It has no "done" callback: signing in stores the
     * session, and the app shell, which observes `ObserveAuthStateUseCase`, replaces this screen.
     */
    @Composable operator fun invoke()
}
