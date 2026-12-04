package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.model.PollOptionEdit
import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.ConversationTypeDto
import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessagePendingSyncDto
import com.techullurgy.howzapp.common.dto.SystemEventDto
import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.responses.ConversationsResponse
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.server.conversation.domain.ConversationNotFound
import com.techullurgy.howzapp.server.conversation.domain.model.Conversation
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationType
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationView
import com.techullurgy.howzapp.server.conversation.domain.model.DeliveryStatus
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.MessageView
import com.techullurgy.howzapp.server.conversation.domain.model.Participant
import com.techullurgy.howzapp.server.conversation.domain.model.PendingAck
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.conversation.domain.model.SyncPage
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.conversation.domain.usecase.AckType
import com.techullurgy.howzapp.server.conversation.domain.usecase.ConversationService
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageService
import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.SyncService
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.security.ActorArgumentResolver
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.context.ReactiveSecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.server.WebFilter
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ConversationControllersTest {
    private val conversations = mockk<ConversationService>(relaxUnitFun = true)
    private val messages = mockk<MessageService>(relaxUnitFun = true)
    private val receipts = mockk<ReceiptService>(relaxUnitFun = true)
    private val sync = mockk<SyncService>()

    private val ann = Actor(UserId("ann"))
    private val chat = ConversationId("c1")
    private val at = Instant.ofEpochMilli(5_000)

    private val client: WebTestClient = run {
        val jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("ann").build()
        val signedIn = WebFilter { exchange, chain ->
            chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(JwtAuthenticationToken(jwt, emptyList())))
        }
        WebTestClient.bindToController(
            SyncController(sync),
            MessagesController(messages, receipts, sync),
            ConversationsController(conversations),
        )
            .controllerAdvice(ApiExceptionHandler())
            .argumentResolvers { it.addCustomResolver(ActorArgumentResolver()) }
            .webFilter<WebTestClient.ControllerSpec>(signedIn)
            .build()
    }

    private fun send(method: HttpMethod, path: String, json: String? = null) =
        client.method(method).uri(path).contentType(MediaType.APPLICATION_JSON).apply { if (json != null) bodyValue(json) }.exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus = HttpStatus.OK): T =
        HttpJson.decodeFromString(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    private fun view(message: Message, status: DeliveryStatus? = DeliveryStatus.SENT, isRead: Boolean? = null, reactions: List<Reaction> = emptyList()) =
        MessageView(message, reactions, starred = false, status = status, isRead = isRead)

    private fun message(seq: Long, content: MessageContent, deleted: Boolean = false, sender: String = "ann") =
        Message(MessageId("m$seq"), chat, seq, UserId(sender), content, at, deleted = deleted)

    @Test
    fun `sending maps the content both ways and echoes the batch id`() {
        val image = MessageContentDto.ImageMessageDto(listOf(MediaDto("x", "https://cdn/x", null, "image/png", 10, 1, 1)), "look")
        val captured = slot<MessageContent>()
        coEvery { messages.send(ann, chat, "b1", capture(captured), MessageId("m0")) } answers { view(message(1, captured.captured)) }

        val body = HttpJson.encodeToString(NewMessageRequest.serializer(), NewMessageRequest("c1", "b1", image, replyTo = "m0"))
        val response = send(HttpMethod.POST, "/api/v1/conversations/messages", body).body<NewMessageResponse>()

        assertEquals("image", assertIs<MessageContent.Other>(captured.captured).kind)
        assertEquals(image, response.originalMessage.content)
        assertEquals("b1", response.localBatchId)
        assertEquals(MessageDeliveryStatusDto.SENT, response.originalMessage.status)
    }

    @Test
    fun `malformed content and ids are 400s, unknown conversations 404`() {
        val noMedia = HttpJson.encodeToString(NewMessageRequest.serializer(), NewMessageRequest("c1", "b1", MessageContentDto.ImageMessageDto(emptyList(), null)))
        assertEquals("chat.message_invalid", send(HttpMethod.POST, "/api/v1/conversations/messages", noMedia).body<ApiProblem>(HttpStatus.BAD_REQUEST).code)

        val badId = HttpJson.encodeToString(NewMessageRequest.serializer(), NewMessageRequest(" ", "b1", MessageContentDto.TextMessageDto("x")))
        assertEquals("chat.id_invalid", send(HttpMethod.POST, "/api/v1/conversations/messages", badId).body<ApiProblem>(HttpStatus.BAD_REQUEST).code)

        coEvery { conversations.get(ann, ConversationId("nope")) } throws ConversationNotFound()
        assertEquals("chat.conversation_not_found", send(HttpMethod.GET, "/api/v1/conversations/nope").body<ApiProblem>(HttpStatus.NOT_FOUND).code)
    }

    @Test
    fun `sync and history pages with pending acks, deleted and system messages`() {
        coEvery { sync.handshake(ann) } returns listOf(chat)
        coEvery { sync.sync(ann, chat, 0, 50) } returns SyncPage(
            chat,
            listOf(
                view(message(1, MessageContent.System(SystemEvent.UserJoined(UserId("bob"))), sender = "bob"), status = null, isRead = false),
                view(message(2, MessageContent.Text("secret"), deleted = true), reactions = listOf(Reaction(UserId("bob"), "👍", at))),
            ),
            listOf(PendingAck(chat, MessageId("m1"), deliveryNeeded = true, readNeeded = true)),
        )
        coEvery { sync.history(ann, chat, Long.MAX_VALUE, 20) } returns listOf(
            view(message(2, MessageContent.Text("hi")), reactions = listOf(Reaction(UserId("bob"), "👍", at))),
        )

        assertEquals(SyncHandshakeResponse(listOf("c1")), send(HttpMethod.POST, "/api/v1/sync/handshake").body<SyncHandshakeResponse>())
        val page = send(HttpMethod.POST, "/api/v1/sync/conversation", """{"conversationId":"c1","lastSeqNo":0,"loadSize":50}""").body<SyncConversationResponse>()
        assertEquals(MessageContentDto.SystemMessageDto(SystemEventDto.UserJoinedDto("bob")), page.messages[0].content)
        assertEquals(false, page.messages[0].isRead)
        assertEquals(MessageContentDto.TextMessageDto(""), page.messages[1].content)
        assertEquals(true, page.messages[1].deleted)
        assertEquals(listOf(MessagePendingSyncDto("c1", "m1", true, true)), page.pendingSyncDto)

        val history = send(HttpMethod.POST, "/api/v1/conversations/messages/history", """{"conversationId":"c1","keySeqNo":${Long.MAX_VALUE},"loadSize":20}""")
            .body<MessageHistoryResponse>()
        assertEquals("👍", history.history.single().reactions.single().emoji)
        assertEquals(5_000, history.history.single().timestamp)
    }

    @Test
    fun `hidden messages go out without content and closed polls say so`() {
        coEvery { sync.history(ann, chat, Long.MAX_VALUE, 20) } returns listOf(
            view(message(2, MessageContent.Text("secret"))).copy(hiddenForMe = true),
            view(message(1, MessageContent.Poll("Q?", listOf(PollOption("a", "A"), PollOption("b", "B")), false, closed = true))),
        )

        val history = send(HttpMethod.POST, "/api/v1/conversations/messages/history", """{"conversationId":"c1","keySeqNo":${Long.MAX_VALUE},"loadSize":20}""")
            .body<MessageHistoryResponse>()

        assertEquals(true, history.history[0].hiddenForMe)
        assertEquals(MessageContentDto.TextMessageDto(""), history.history[0].content)
        assertEquals(true, (history.history[1].content as MessageContentDto.PollMessageDto).closed)
    }

    @Test
    fun `message changes reach the use cases`() {
        val m = MessageId("m1")
        send(HttpMethod.POST, "/api/v1/conversations/messages/acks", """{"conversationId":"c1","messageId":"m1","type":"READ"}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/reactions", """{"conversationId":"c1","messageId":"m1","emoji":null}""").expectStatus().isOk
        send(HttpMethod.PATCH, "/api/v1/conversations/messages", """{"conversationId":"c1","messageId":"m1","text":"new"}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/delete", """{"conversationId":"c1","messageId":"m1"}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/star", """{"conversationId":"c1","messageId":"m1","starred":true}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/poll-vote", """{"conversationId":"c1","messageId":"m1","optionIds":["a"]}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/delete-for-me", """{"conversationId":"c1","messageId":"m1"}""").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/messages/poll-close", """{"conversationId":"c1","messageId":"m1"}""").expectStatus().isOk
        send(HttpMethod.PATCH, "/api/v1/conversations/messages/poll", """{"conversationId":"c1","messageId":"m1","question":"Q","options":[{"id":"a","title":"A"},{"title":"B"}]}""").expectStatus().isOk

        coVerify { receipts.ack(ann, chat, m, AckType.READ) }
        coVerify { messages.react(ann, chat, m, null) }
        coVerify { messages.edit(ann, chat, m, "new") }
        coVerify { messages.delete(ann, chat, m) }
        coVerify { messages.star(ann, chat, m, true) }
        coVerify { messages.votePoll(ann, chat, m, listOf("a")) }
        coVerify { messages.deleteForMe(ann, chat, m) }
        coVerify { messages.closePoll(ann, chat, m) }
        coVerify { messages.editPoll(ann, chat, m, "Q", listOf(PollOptionEdit("a", "A"), PollOptionEdit(null, "B"))) }
    }

    @Test
    fun `conversations are listed, created and managed`() {
        val group = Conversation(
            ConversationId("g1"), ConversationType.GROUP, "Trip", null, UserId("ann"), at, 3,
            listOf(Participant(UserId("ann"), true, at), Participant(UserId("bob"), false, at)),
        )
        val direct = Conversation(chat, ConversationType.DIRECT, null, null, UserId("ann"), at, 0, listOf(Participant(UserId("ann"), false, at), Participant(UserId("bob"), false, at)))
        coEvery { conversations.list(ann) } returns listOf(ConversationView(direct, UserId("bob"), 2))
        coEvery { conversations.createDirect(ann, UserId("bob")) } returns ConversationView(direct, UserId("bob"), 0)
        coEvery { conversations.createGroup(ann, "Trip", listOf(UserId("bob")), null) } returns ConversationView(group, null, 0)
        coEvery { conversations.updateGroup(ann, group.id, "Holiday", null) } returns ConversationView(group.copy(title = "Holiday"), null, 0)

        val listed = send(HttpMethod.GET, "/api/v1/conversations").body<ConversationsResponse>().conversations.single()
        assertEquals(ConversationDto("c1", ConversationTypeDto.DIRECT, "bob", null, null, listOf("ann", "bob"), emptyList(), "ann", 5_000, 0, 2), listed)
        assertEquals("c1", send(HttpMethod.POST, "/api/v1/conversations/direct", """{"userId":"bob"}""").body<ConversationDto>().conversationId)
        val created = send(HttpMethod.POST, "/api/v1/conversations/group", """{"title":"Trip","participantIds":["bob"]}""").body<ConversationDto>(HttpStatus.CREATED)
        assertEquals(listOf("ann"), created.admins)
        assertEquals("Holiday", send(HttpMethod.PATCH, "/api/v1/conversations/g1", """{"title":"Holiday"}""").body<ConversationDto>().title)

        send(HttpMethod.POST, "/api/v1/conversations/g1/participants", """{"userId":"cid"}""").expectStatus().isOk
        send(HttpMethod.DELETE, "/api/v1/conversations/g1/participants/cid").expectStatus().isOk
        send(HttpMethod.POST, "/api/v1/conversations/g1/admins/bob").expectStatus().isOk
        send(HttpMethod.DELETE, "/api/v1/conversations/g1/admins/bob").expectStatus().isOk
        coVerify { conversations.addParticipant(ann, group.id, UserId("cid")) }
        coVerify { conversations.removeParticipant(ann, group.id, UserId("cid")) }
        coVerify { conversations.setAdmin(ann, group.id, UserId("bob"), true) }
        coVerify { conversations.setAdmin(ann, group.id, UserId("bob"), false) }
    }
}
