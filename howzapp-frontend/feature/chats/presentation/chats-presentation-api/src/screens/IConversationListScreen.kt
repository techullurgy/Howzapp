package com.techullurgy.howzapp.feature.chats.presentation.api.screens

import androidx.compose.runtime.Composable

interface IConversationListScreen {
    /** The user's conversations; [onOpenConversation] is called with the id of the tapped one. */
    @Composable operator fun invoke(onOpenConversation: (conversationId: String) -> Unit)
}
