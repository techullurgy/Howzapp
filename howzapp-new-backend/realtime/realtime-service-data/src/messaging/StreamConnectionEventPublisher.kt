package com.techullurgy.howzapp.server.realtime.data.messaging

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.realtime.domain.port.ConnectionEventPublisher
import java.time.Instant

/** `realtime.user-connection` on the `realtimeConnections` binding (topic `realtime.connections`), keyed by user. */
class StreamConnectionEventPublisher(private val publisher: EventPublisher) : ConnectionEventPublisher {

    override suspend fun connectionChanged(userId: UserId, online: Boolean, at: Instant) = publisher.publish(
        binding = BINDING,
        type = EventTypes.USER_CONNECTION,
        key = userId.value,
        payload = UserConnectionEvent(userId.value, online, at.toEpochMilli()),
        serializer = UserConnectionEvent.serializer(),
    )

    companion object {
        const val BINDING = "realtimeConnections"
    }
}
