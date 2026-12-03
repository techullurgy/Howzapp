package com.techullurgy.howzapp.feature.chats.data.sync

import com.techullurgy.howzapp.common.websocket.ChatBasedClientToServer
import com.techullurgy.howzapp.common.websocket.ChatBasedServerToClient
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.feature.chats.domain.api.events.ChatEvent
import kotlin.time.Instant

internal fun ChatBasedServerToClient.toChatEventIncoming(): ChatEvent.Incoming = when (this) {
    ChatServerEvents.SyncTrigger -> ChatEvent.Incoming.SyncTriggerEvent

    is ChatServerEvents.MessageUpdated -> ChatEvent.Incoming.MessageUpdateEvent(
        conversationId = conversationId,
        messageId = messageId
    )

    is ChatServerEvents.DeliveryReceiptRequired -> ChatEvent.Incoming.ReceivedRequiredEvent(
        conversationId = conversationId,
        messageId = messageId,
        timestamp = Instant.fromEpochMilliseconds(timestamp)
    )

    is ChatServerEvents.ReadReceiptRequired -> ChatEvent.Incoming.ReadRequiredEvent(
        conversationId = conversationId,
        messageId = messageId,
        timestamp = Instant.fromEpochMilliseconds(timestamp)
    )
}

/**
 * The client sends nothing chat-related over the WebSocket yet (sends and acks go over HTTP),
 * so ChatEvent.Outgoing has no events to map.
 */
internal fun ChatEvent.Outgoing.toChatBasedClientToServer(): ChatBasedClientToServer =
    throw UnsupportedOperationException("No outgoing chat WebSocket events are defined: $this")
