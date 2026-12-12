package com.techullurgy.howzapp.server.status.data.messaging

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.status.domain.model.StatusEvent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class RealtimeStatusNotifierTest {
    private val sent = mutableListOf<Pair<String, RealtimeDelivery>>()
    private val publisher = object : EventPublisher {
        override suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>) {
            assertEquals(RealtimeStatusNotifier.BINDING to EventTypes.DELIVERY, binding to type)
            sent += key to MessagingJson.decodeFromJsonElement(RealtimeDelivery.serializer(), MessagingJson.encodeToJsonElement(serializer, payload))
        }
    }

    @Test
    fun `status events become websocket events the client can decode, once per recipient`() = runTest {
        RealtimeStatusNotifier(publisher).notify(
            listOf(
                StatusNotification(UserId("ann"), StatusEvent.SyncTrigger),
                StatusNotification(UserId("ann"), StatusEvent.SyncTrigger),
                StatusNotification(UserId("bob"), StatusEvent.Viewed(StatusId("s1"), UserId("ann"), Instant.ofEpochMilli(9))),
            ),
        )

        assertEquals(listOf("ann", "bob"), sent.map { it.first })
        assertEquals(
            listOf(StatusServerEvents.SyncTrigger, StatusServerEvents.StatusViewed("s1", "ann", 9)),
            sent.map { WebSocketJson.decodeFromString(WebSocketJson.serializersModule.serializer<ServerToClient>(), it.second.event.toString()) },
        )
    }
}
