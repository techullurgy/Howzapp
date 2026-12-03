package com.techullurgy.howzapp.feature.chats.data.sync

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatBasedServerToClient
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.feature.chats.domain.api.events.ChatEvent
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class ChatEventMappersTest {

    /** Decodes a frame the way BaseNetworkModule's WebSocketManager does. */
    private fun decode(frame: String): ServerToClient =
        WebSocketJson.decodeFromString(WebSocketJson.serializersModule.serializer<ServerToClient>(), frame)

    @Test
    fun `when frames arrive then each chat event decodes and maps to its domain event`() {
        val cases = mapOf(
            """{"type":"chat.sync_trigger"}""" to ChatEvent.Incoming.SyncTriggerEvent,
            """{"type":"chat.message_updated","conversationId":"c1","messageId":"m1"}""" to
                ChatEvent.Incoming.MessageUpdateEvent("c1", "m1"),
            """{"type":"chat.delivery_receipt_required","conversationId":"c1","messageId":"m1","timestamp":1000}""" to
                ChatEvent.Incoming.ReceivedRequiredEvent("c1", "m1", Instant.fromEpochMilliseconds(1000)),
            """{"type":"chat.read_receipt_required","conversationId":"c1","messageId":"m1","timestamp":2000}""" to
                ChatEvent.Incoming.ReadRequiredEvent("c1", "m1", Instant.fromEpochMilliseconds(2000)),
        )

        cases.forEach { (frame, expected) ->
            val event = assertIs<ChatBasedServerToClient>(decode(frame), frame)
            assertEquals(expected, event.toChatEventIncoming(), frame)
        }
    }

    @Test
    fun `when an event is encoded then it round trips through WebSocketJson`() {
        val event: ServerToClient = ChatServerEvents.ReadReceiptRequired("c1", "m1", 2000)
        val serializer = WebSocketJson.serializersModule.serializer<ServerToClient>()

        val frame = WebSocketJson.encodeToString(serializer, event)

        assertEquals(event, WebSocketJson.decodeFromString(serializer, frame))
    }
}
