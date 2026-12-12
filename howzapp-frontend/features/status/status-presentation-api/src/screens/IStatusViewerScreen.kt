package com.techullurgy.howzapp.feature.status.presentation.api.screens

import androidx.compose.runtime.Composable

interface IStatusViewerScreen {
    /**
     * @param startUserId whose statuses to open first; null (or a user without statuses) starts
     * with the most recently updated user.
     * @param onClose called when the user closes the viewer or the last status is finished.
     */
    @Composable operator fun invoke(startUserId: String?, onClose: () -> Unit)
}
