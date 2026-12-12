package com.techullurgy.howzapp.feature.chats.presentation.api.screens

import androidx.compose.runtime.Composable

interface INewGroupScreen {
    /** Picks members, then a name; [onCreated] gets the new group's conversation id, [onClose] leaves without one. */
    @Composable operator fun invoke(onClose: () -> Unit, onCreated: (conversationId: String) -> Unit)
}

interface IGroupInfoScreen {
    /** A group's name, photo, members and admins, and leaving it; [onAddMembers] opens the member picker. */
    @Composable operator fun invoke(conversationId: String, onBack: () -> Unit, onAddMembers: () -> Unit)
}

interface IAddGroupMembersScreen {
    /** Picks contacts to add to the group; [onClose] when done or cancelled. */
    @Composable operator fun invoke(conversationId: String, onClose: () -> Unit)
}

interface IStarredMessagesScreen {
    /** The chat's starred messages, newest first, each with a button to unstar it; tapping one shows it in the chat. */
    @Composable operator fun invoke(conversationId: String, onBack: () -> Unit)
}

interface ICreatePollScreen {
    /**
     * Composes a poll (question, 2..12 options, one or several answers) and sends it to the chat; with
     * [editMessageId] it edits that poll of yours instead (votes of kept options stay).
     */
    @Composable operator fun invoke(conversationId: String, editMessageId: String?, onClose: () -> Unit)
}
