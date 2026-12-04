package com.techullurgy.howzapp.server.conversation.data.messaging

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import kotlinx.serialization.serializer

/**
 * Hands each notification to the realtime service (`realtime.delivery` on the `realtimeOutbound` binding, keyed by
 * recipient), as the howzapp-common websocket event encoded with the client's own serializer. Repeated sync triggers
 * for one recipient in one call are sent once.
 */
class RealtimeChatNotifier(private val publisher: EventPublisher) : ChatNotifier {

    override suspend fun notify(notifications: List<ChatNotification>) = notifications.distinct().forEach { notification ->
        publisher.publish(
            binding = BINDING,
            type = EventTypes.DELIVERY,
            key = notification.recipient.value,
            payload = RealtimeDelivery(
                recipientId = notification.recipient.value,
                event = WebSocketJson.encodeToJsonElement(eventSerializer, notification.event.toEvent()),
            ),
            serializer = RealtimeDelivery.serializer(),
        )
    }

    companion object {
        const val BINDING = "realtimeOutbound"
        private val eventSerializer = WebSocketJson.serializersModule.serializer<ServerToClient>()
    }
}

internal fun ChatEvent.toEvent(): ServerToClient = when (this) {
    ChatEvent.SyncTrigger -> ChatServerEvents.SyncTrigger
    is ChatEvent.MessageUpdated -> ChatServerEvents.MessageUpdated(conversationId.value, messageId.value)
    is ChatEvent.DeliveryReceiptRequired -> ChatServerEvents.DeliveryReceiptRequired(conversationId.value, messageId.value, timestamp.toEpochMilli())
}
