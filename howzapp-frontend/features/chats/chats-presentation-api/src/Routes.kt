package com.techullurgy.howzapp.feature.chats.presentation.api

import com.techullurgy.howzapp.core.navigation.AppNavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface ChatRoute: AppNavKey {

    @Serializable data object ConversationListRoute: ChatRoute

    @Serializable data class ConversationRoute(val conversationId: String): ChatRoute

    /** Creating a group: pick members, then name it. */
    @Serializable data object NewGroupRoute: ChatRoute

    /** A group's name, photo, members and admins. */
    @Serializable data class GroupInfoRoute(val conversationId: String): ChatRoute

    /** Picking contacts to add to a group (admins). */
    @Serializable data class AddGroupMembersRoute(val conversationId: String): ChatRoute

    /** A chat's starred messages. */
    @Serializable data class StarredMessagesRoute(val conversationId: String): ChatRoute

    /** Composing a poll for a chat, or editing your poll [editMessageId]. */
    @Serializable data class CreatePollRoute(val conversationId: String, val editMessageId: String? = null): ChatRoute

    /** Plays the video of one message, full size. It does not need the video to be downloaded. */
    @Serializable data class VideoMessagePlayerRoute(val conversationId: String, val messageId: String): ChatRoute
}