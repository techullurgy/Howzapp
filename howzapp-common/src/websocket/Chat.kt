package com.techullurgy.howzapp.common.websocket

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ChatBasedServerToClient: ServerToClient

@Serializable
sealed interface ChatBasedClientToServer: ClientToServer

/**
 * Server → client chat events. Each is a hint: the client fetches the actual data over HTTP.
 * Timestamps are epoch milliseconds.
 */
object ChatServerEvents {

    /** Something changed in one or more conversations; run a sync. */
    @Serializable
    @SerialName("chat.sync_trigger")
    data object SyncTrigger : ChatBasedServerToClient

    /** A message was edited, deleted or reacted to. */
    @Serializable
    @SerialName("chat.message_updated")
    data class MessageUpdated(
        val conversationId: String,
        val messageId: String,
    ) : ChatBasedServerToClient

    /** The sender is waiting for this device to acknowledge delivery of a message. */
    @Serializable
    @SerialName("chat.delivery_receipt_required")
    data class DeliveryReceiptRequired(
        val conversationId: String,
        val messageId: String,
        val timestamp: Long,
    ) : ChatBasedServerToClient

    /** The sender is waiting for this device to acknowledge reading a message. */
    @Serializable
    @SerialName("chat.read_receipt_required")
    data class ReadReceiptRequired(
        val conversationId: String,
        val messageId: String,
        val timestamp: Long,
    ) : ChatBasedServerToClient
}
