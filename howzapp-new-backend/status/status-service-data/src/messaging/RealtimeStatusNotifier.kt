package com.techullurgy.howzapp.server.status.data.messaging

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.status.domain.model.StatusEvent
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import com.techullurgy.howzapp.server.status.domain.port.StatusNotifier
import kotlinx.serialization.serializer

/**
 * Hands each notification to the realtime service (`realtime.delivery` on the `realtimeOutbound` binding, keyed by
 * recipient), as the howzapp-common websocket event. Repeated notifications in one call are sent once.
 */
class RealtimeStatusNotifier(private val publisher: EventPublisher) : StatusNotifier {

    override suspend fun notify(notifications: List<StatusNotification>) = notifications.distinct().forEach { notification ->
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

internal fun StatusEvent.toEvent(): ServerToClient = when (this) {
    StatusEvent.SyncTrigger -> StatusServerEvents.SyncTrigger
    is StatusEvent.Viewed -> StatusServerEvents.StatusViewed(statusId.value, viewer.value, viewedAt.toEpochMilli())
}
