package com.techullurgy.howzapp.server.user.data.messaging

import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PresenceView
import com.techullurgy.howzapp.server.user.domain.model.UserView
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class MessagingAdaptersTest {
    private val publisher = RecordingEventPublisher()
    private val ann = UserId("u1")
    private val bob = UserId("u2")
    private val at = Instant.ofEpochMilli(5_000)

    @Test
    fun `contact changes go to user events keyed by owner`() = runTest {
        val events = StreamUserEventPublisher(publisher)
        events.contactAdded(ann, bob, at)
        events.contactRemoved(ann, bob, at)

        assertEquals(listOf(EventTypes.CONTACT_ADDED, EventTypes.CONTACT_REMOVED), publisher.sent.map { it.type })
        publisher.sent.forEach { sent ->
            assertEquals(StreamUserEventPublisher.BINDING, sent.binding)
            assertEquals("u1", sent.key)
            assertEquals(ContactChangedEvent("u1", "u2", 5_000), MessagingJson.decodeFromJsonElement(ContactChangedEvent.serializer(), sent.payload))
        }
    }

    @Test
    fun `notifications become websocket events the client can decode`() = runTest {
        RealtimeUserNotifier(publisher).notify(
            listOf(
                Notification(bob, Notification.Payload.UserUpdated(UserView(ann, "+15550000001", "Ann", null, "Hi"))),
                Notification(ann, Notification.Payload.ContactsChanged),
                Notification(bob, Notification.Payload.PresenceChanged(PresenceView(ann, PresenceState.OFFLINE, at))),
            ),
        )

        assertEquals(listOf("u2", "u1", "u2"), publisher.sent.map { it.key })
        val deliveries = publisher.sent.map {
            assertEquals(RealtimeUserNotifier.BINDING, it.binding)
            assertEquals(EventTypes.DELIVERY, it.type)
            MessagingJson.decodeFromJsonElement(RealtimeDelivery.serializer(), it.payload)
        }
        assertEquals(listOf("u2", "u1", "u2"), deliveries.map { it.recipientId })
        assertEquals("user.updated", deliveries[0].event.jsonObject["type"]?.jsonPrimitive?.content)

        // Exactly what the app does with a websocket frame.
        val decoded = deliveries.map {
            WebSocketJson.decodeFromString(WebSocketJson.serializersModule.serializer<ServerToClient>(), it.event.toString())
        }
        assertEquals(
            listOf(
                UserServerEvents.UserUpdated(UserDto("u1", "+15550000001", "Ann", null, "Hi")),
                UserServerEvents.ContactsSyncTrigger,
                PresenceServerEvents.PresenceChanged("u1", PresenceStateDto.OFFLINE, 5_000),
            ),
            decoded,
        )
    }
}
