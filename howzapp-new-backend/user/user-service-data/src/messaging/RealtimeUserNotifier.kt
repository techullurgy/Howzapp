package com.techullurgy.howzapp.server.user.data.messaging

import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import kotlinx.serialization.serializer

/**
 * Hands each notification to the realtime service (`realtime.delivery` on the `realtimeOutbound` binding, topic
 * `realtime.outbound`, keyed by recipient so one user's events stay in order). The event is the howzapp-common
 * websocket event, encoded with the client's own serializer so its `type` discriminator matches.
 */
class RealtimeUserNotifier(private val publisher: EventPublisher) : UserNotifier {

    override suspend fun notify(notifications: List<Notification>) = notifications.forEach { notification ->
        publisher.publish(
            binding = BINDING,
            type = EventTypes.DELIVERY,
            key = notification.recipient.value,
            payload = RealtimeDelivery(
                recipientId = notification.recipient.value,
                event = WebSocketJson.encodeToJsonElement(eventSerializer, notification.payload.toEvent()),
            ),
            serializer = RealtimeDelivery.serializer(),
        )
    }

    companion object {
        const val BINDING = "realtimeOutbound"
        private val eventSerializer = WebSocketJson.serializersModule.serializer<ServerToClient>()
    }
}

internal fun Notification.Payload.toEvent(): ServerToClient = when (this) {
    is Notification.Payload.UserUpdated -> UserServerEvents.UserUpdated(
        UserDto(
            userId = user.userId.value,
            phone = user.phone,
            displayName = user.displayName,
            avatarUrl = user.avatarUrl,
            about = user.about,
        ),
    )
    Notification.Payload.ContactsChanged -> UserServerEvents.ContactsSyncTrigger
    is Notification.Payload.PresenceChanged -> PresenceServerEvents.PresenceChanged(
        userId = presence.userId.value,
        state = when (presence.state) {
            PresenceState.ONLINE -> PresenceStateDto.ONLINE
            PresenceState.OFFLINE -> PresenceStateDto.OFFLINE
            PresenceState.UNKNOWN -> PresenceStateDto.UNKNOWN
        },
        lastSeen = presence.lastSeen?.toEpochMilli(),
    )
}
