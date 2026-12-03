package com.techullurgy.howzapp.feature.chats.presentation.api.screens

import androidx.compose.runtime.Composable

interface IVideoMessagePlayerScreen {
    /**
     * Plays the video of a message, from the device when it is downloaded, from the internet otherwise.
     * Fills the size it is given. [onClose] is called when the user closes it.
     */
    @Composable operator fun invoke(conversationId: String, messageId: String, onClose: () -> Unit)
}
