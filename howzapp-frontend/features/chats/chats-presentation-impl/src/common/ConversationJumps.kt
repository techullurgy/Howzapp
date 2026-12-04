package com.techullurgy.howzapp.feature.chats.presentation.impl.common

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.koin.core.annotation.Singleton

/**
 * "Show this message" requests from screens above a conversation (starred messages): the screen asks, goes back, and
 * the conversation takes the request when it is shown again and scrolls to the message.
 */
@Singleton
internal class ConversationJumps {
    /** conversationId → the message to show there. */
    val requests: StateFlow<Map<String, String>>
        field = MutableStateFlow<Map<String, String>>(emptyMap())

    fun request(conversationId: String, messageId: String) = requests.update { it + (conversationId to messageId) }

    /** The pending request for [conversationId], once: it is removed. */
    fun take(conversationId: String): String? {
        var taken: String? = null
        requests.update { current -> taken = current[conversationId]; current - conversationId }
        return taken
    }
}
