package com.techullurgy.howzapp.feature.chats.presentation.api.screens

import androidx.compose.runtime.Composable

interface IConversationScreen {
    /**
     * @param onOpenVideo called with the message id when a video message is tapped.
     * @param onOpenGroupInfo called when a group's header is tapped.
     * @param onOpenStarredMessages called from the chat's menu.
     * @param onCreatePoll called from the composer's attach menu.
     * @param onEditPoll called with the poll's message id when you edit one of your polls.
     */
    @Composable operator fun invoke(
        conversationId: String,
        onOpenVideo: (messageId: String) -> Unit = {},
        onOpenGroupInfo: () -> Unit = {},
        onOpenStarredMessages: () -> Unit = {},
        onCreatePoll: () -> Unit = {},
        onEditPoll: (messageId: String) -> Unit = {},
    )
}
