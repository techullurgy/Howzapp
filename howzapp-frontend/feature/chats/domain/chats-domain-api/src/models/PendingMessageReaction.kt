package com.techullurgy.howzapp.feature.chats.domain.api.models

import kotlin.time.Instant

/**
 * A reaction change made on this device, waiting to be sent. [emoji] null = reaction removed.
 * Changes are sent in [createdAt] order, so the server ends with the latest one.
 */
data class PendingMessageReaction(
    val id: String,
    val conversationId: String,
    val messageId: String,
    val emoji: String?,
    val createdAt: Instant,
)
