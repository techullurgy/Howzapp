package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/**
 * Sets the sender's reaction on a message. A user has at most one reaction per message:
 * [emoji] replaces the previous one, and null removes it.
 */
@Serializable
data class MessageReactionRequest(
    val conversationId: String,
    val messageId: String,
    val emoji: String?,
)
