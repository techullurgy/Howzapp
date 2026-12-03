package com.techullurgy.howzapp.feature.chats.presentation.api.screens

import androidx.compose.runtime.Composable

interface IConversationScreen {
    /** @param onOpenVideo called with the message id when a video message is tapped. */
    @Composable operator fun invoke(conversationId: String, onOpenVideo: (messageId: String) -> Unit = {})
}
