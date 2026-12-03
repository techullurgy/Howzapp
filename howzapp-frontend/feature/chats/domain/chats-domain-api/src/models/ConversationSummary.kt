package com.techullurgy.howzapp.feature.chats.domain.api.models

/** One entry of the conversations list. */
data class ConversationSummary(
    val conversation: Conversation,
    /** Newest message of the conversation, null while it has none. */
    val lastMessage: ConversationMessage?,
    /** Incoming messages not read yet. */
    val unreadCount: Int
) {
    val conversationId: String get() = conversation.conversationId
}
