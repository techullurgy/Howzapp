package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.requests.MessageAckRequest
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.MessageReactionRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.SyncConversationRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.fakeserver.chats.ConversationDto
import com.techullurgy.howzapp.fakeserver.chats.ConversationsResponse
import com.techullurgy.howzapp.fakeserver.chats.CreateGroupRequest
import com.techullurgy.howzapp.fakeserver.chats.DeleteMessageRequest
import com.techullurgy.howzapp.fakeserver.chats.EditMessageRequest
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.client.call.body
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatsTest {

    @Test
    fun `seeded chats sync in pages and history goes newest first`() = fakeServerTest { _, client ->
        val ids = client.postJson("/api/v1/sync/handshake", ALEX, Unit).body<SyncHandshakeResponse>().conversations
        assertEquals(7, ids.size)

        val first = client.postJson("/api/v1/sync/conversation", ALEX, SyncConversationRequest(SeedData.DIRECT_MAYA, 0, 5))
            .body<SyncConversationResponse>()
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), first.messages.map { it.seqNo })
        val photos = first.messages[2]
        assertEquals(MessageDeliveryStatusDto.READ, photos.status)
        assertEquals("http://localhost/media/message_pic_1", (photos.content as MessageContentDto.ImageMessageDto).medias[0].url)
        assertEquals(4, (photos.content as MessageContentDto.ImageMessageDto).medias[0].width)
        assertTrue(first.pendingSyncDto.isNotEmpty()) // Maya's last two messages are unread

        val all = client.postJson("/api/v1/sync/conversation", ALEX, SyncConversationRequest(SeedData.DIRECT_MAYA, 0, 200))
            .body<SyncConversationResponse>().messages
        val history = client.postJson("/api/v1/conversations/messages/history", ALEX, MessageHistoryRequest(SeedData.DIRECT_MAYA, Long.MAX_VALUE, 3))
            .body<MessageHistoryResponse>().history
        assertEquals(all.takeLast(3).reversed().map { it.messageId }, history.map { it.messageId })
        assertEquals(false, history.first().isRead)
        assertNull(history.first().status)
        assertEquals(MessageDeliveryStatusDto.DELIVERED, all.single { it.content == MessageContentDto.TextMessageDto("See you Saturday 👋") }.status)
        assertTrue(all.single { it.deleted }.content == MessageContentDto.TextMessageDto(""))

        assertEquals(HttpStatusCode.Forbidden, client.postJson("/api/v1/sync/conversation", "dev-u-omar", SyncConversationRequest(SeedData.DIRECT_MAYA, 0, 5)).status)
    }

    @Test
    fun `sending notifies the recipient and receipts flow back to the sender`() = fakeServerTest { _, client ->
        client.webSocket("/ws", request = { bearerAuth(ALEX) }) {
            val alex = this
            client.webSocket("/ws", request = { bearerAuth(MAYA) }) {
                awaitEvent<ChatServerEvents.SyncTrigger>() // on connect

                val request = NewMessageRequest(SeedData.DIRECT_MAYA, "batch-1", MessageContentDto.TextMessageDto("Hello Maya"))
                val sent = client.postJson("/api/v1/conversations/messages", ALEX, request).body<NewMessageResponse>()
                assertEquals("batch-1", sent.localBatchId)
                assertEquals(MessageDeliveryStatusDto.SENT, sent.originalMessage.status)
                val retried = client.postJson("/api/v1/conversations/messages", ALEX, request).body<NewMessageResponse>()
                assertEquals(sent.originalMessage.messageId, retried.originalMessage.messageId)

                awaitEvent<ChatServerEvents.SyncTrigger>()
                val message = sent.originalMessage
                client.postJson("/api/v1/conversations/messages/acks", MAYA, MessageAckRequest(message.conversationId, message.messageId, MessageAckTypeDto.DELIVERED))
                alex.awaitEvent<ChatServerEvents.MessageUpdated> { it.messageId == message.messageId }
                client.postJson("/api/v1/conversations/messages/acks", MAYA, MessageAckRequest(message.conversationId, message.messageId, MessageAckTypeDto.READ))
                alex.awaitEvent<ChatServerEvents.MessageUpdated> { it.messageId == message.messageId }

                val refreshed = client.postJson("/api/v1/conversations/messages/history", ALEX, MessageHistoryRequest(message.conversationId, message.seqNo + 1, 1))
                    .body<MessageHistoryResponse>().history.single()
                assertEquals(MessageDeliveryStatusDto.READ, refreshed.status)

                client.postJson("/api/v1/conversations/messages/reactions", MAYA, MessageReactionRequest(message.conversationId, message.messageId, "🔥"))
                alex.awaitEvent<ChatServerEvents.MessageUpdated> { it.messageId == message.messageId }
                client.patch("/api/v1/conversations/messages") {
                    bearerAuth(ALEX)
                    contentType(ContentType.Application.Json)
                    setBody(EditMessageRequest(message.conversationId, message.messageId, "Hello Maya!"))
                }
                awaitEvent<ChatServerEvents.MessageUpdated> { it.messageId == message.messageId }

                val edited = client.postJson("/api/v1/conversations/messages/history", MAYA, MessageHistoryRequest(message.conversationId, message.seqNo + 1, 1))
                    .body<MessageHistoryResponse>().history.single()
                assertTrue(edited.edited)
                assertEquals("🔥", edited.reactions.single().emoji)
                assertEquals(true, edited.isRead)

                assertEquals(
                    HttpStatusCode.Forbidden,
                    client.postJson("/api/v1/conversations/messages/delete", MAYA, DeleteMessageRequest(message.conversationId, message.messageId)).status,
                )
            }
        }
    }

    @Test
    fun `a fetched but unacknowledged message is asked for on reconnect`() = fakeServerTest { _, client ->
        client.postJson("/api/v1/sync/conversation", ALEX, SyncConversationRequest(SeedData.DIRECT_SOFIA, 0, 50))
        client.webSocket("/ws", request = { bearerAuth(ALEX) }) {
            val required = awaitEvent<ChatServerEvents.DeliveryReceiptRequired> { it.conversationId == SeedData.DIRECT_SOFIA }
            assertTrue(required.timestamp > 0)
        }
    }

    @Test
    fun `groups can be created and listed`() = fakeServerTest { _, client ->
        val group = client.postJson("/api/v1/conversations/group", ALEX, CreateGroupRequest("Climbing", listOf("u-noah", "u-liam")))
        assertEquals(HttpStatusCode.Created, group.status)
        val created = group.body<ConversationDto>()
        assertEquals(listOf("u-alex", "u-noah", "u-liam"), created.participants)
        assertEquals(3, created.lastSeqNo) // a join message per member

        val list = client.get("/api/v1/conversations") { bearerAuth("dev-u-noah") }.body<ConversationsResponse>().conversations
        assertTrue(list.any { it.conversationId == created.conversationId })
        val direct = list.single { it.conversationId == SeedData.DIRECT_NOAH }
        assertEquals("u-alex", direct.peerId)
    }
}
