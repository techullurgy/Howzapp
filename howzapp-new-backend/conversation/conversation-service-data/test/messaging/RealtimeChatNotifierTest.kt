package com.techullurgy.howzapp.server.conversation.data.messaging

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.messaging.EventPublisher
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

class RealtimeChatNotifierTest {
    private val sent = mutableListOf<Triple<String, String, RealtimeDelivery>>()
    private val publisher = object : EventPublisher {
        override suspend fun <T> publish(binding: String, type: String, key: String, payload: T, serializer: KSerializer<T>) {
            sent += Triple(binding, key, MessagingJson.decodeFromJsonElement(RealtimeDelivery.serializer(), MessagingJson.encodeToJsonElement(serializer, payload)))
            assertEquals(EventTypes.DELIVERY, type)
        }
    }

    @Test
    fun `chat events become websocket events the client can decode, once per recipient`() = runTest {
        val c = ConversationId("c1")
        val m = MessageId("m1")
        RealtimeChatNotifier(publisher).notify(
            listOf(
                ChatNotification(UserId("ann"), ChatEvent.SyncTrigger),
                ChatNotification(UserId("ann"), ChatEvent.SyncTrigger),
                ChatNotification(UserId("bob"), ChatEvent.MessageUpdated(c, m)),
                ChatNotification(UserId("bob"), ChatEvent.DeliveryReceiptRequired(c, m, Instant.ofEpochMilli(7))),
            ),
        )

        assertEquals(listOf("ann", "bob", "bob"), sent.map { it.second })
        assertEquals(setOf(RealtimeChatNotifier.BINDING), sent.map { it.first }.toSet())
        assertEquals(
            listOf(ChatServerEvents.SyncTrigger, ChatServerEvents.MessageUpdated("c1", "m1"), ChatServerEvents.DeliveryReceiptRequired("c1", "m1", 7)),
            sent.map { WebSocketJson.decodeFromString(WebSocketJson.serializersModule.serializer<ServerToClient>(), it.third.event.toString()) },
        )
    }
}
