package com.techullurgy.howzapp.feature.status.presentation.api.screens

import androidx.compose.runtime.Composable
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart

interface IStatusCreatorScreen {
    /**
     * Composes and posts a status: a photo or video from the camera or the gallery, a text on a
     * coloured background, or a voice recording.
     *
     * @param start which capture mode opens first.
     * @param onClose called when the user leaves, or once the status is queued for posting.
     */
    @Composable operator fun invoke(start: StatusCreatorStart, onClose: () -> Unit)
}
