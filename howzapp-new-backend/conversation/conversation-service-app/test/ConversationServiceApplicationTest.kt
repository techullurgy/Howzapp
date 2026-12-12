package com.techullurgy.howzapp.server.conversation

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.SystemEventDto
import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.responses.ConversationsResponse
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.decodeEnvelope
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.cloud.stream.binder.test.InputDestination
import org.springframework.cloud.stream.binder.test.OutputDestination
import org.springframework.cloud.stream.binder.test.TestChannelBinderConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.messaging.support.MessageBuilder
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The whole conversation service: HTTP with access tokens signed by a test key, H2 + Flyway for Postgres (with real
 * transactions), and the Stream test binder for Kafka (account and connection events in, realtime deliveries out).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(TestChannelBinderConfiguration::class, ConversationServiceApplicationTest.Tokens::class)
class ConversationServiceApplicationTest(
    @Autowired private val client: WebTestClient,
    @Autowired private val input: InputDestination,
    @Autowired private val output: OutputDestination,
    @Autowired private val tokens: Tokens,
) {
    @TestConfiguration
    class Tokens {
        private val key: RSAKey = RSAKeyGenerator(2048).keyID("test").generate()
        private val encoder = NimbusJwtEncoder(ImmutableJWKSet(JWKSet(key)))

        @Bean
        fun jwtDecoder(): ReactiveJwtDecoder = NimbusReactiveJwtDecoder.withPublicKey(key.toRSAPublicKey()).build()

        fun accessToken(userId: String): String = encoder.encode(
            JwtEncoderParameters.from(
                JwtClaimsSet.builder().issuer("https://auth.howzapp").subject(userId)
                    .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build(),
            ),
        ).tokenValue
    }

    private fun call(method: HttpMethod, path: String, userId: String, body: String? = null) =
        client.method(method).uri(path)
            .headers { it.setBearerAuth(tokens.accessToken(userId)) }
            .contentType(MediaType.APPLICATION_JSON)
            .apply { if (body != null) bodyValue(body) }
            .exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus = HttpStatus.OK): T =
        HttpJson.decodeFromString(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    private fun <T> publish(destination: String, type: String, key: String, payload: T, serializer: KSerializer<T>) = input.send(
        MessageBuilder.withPayload(
            EventEnvelope(UUID.randomUUID().toString(), type, key, Instant.now().toEpochMilli(), MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
        ).build(),
        destination,
    )

    private fun accounts(vararg ids: String) = ids.forEach {
        publish("auth.events", EventTypes.ACCOUNT_CREATED, it, AccountCreatedEvent(it, "+1555${it.hashCode()}", 1_000), AccountCreatedEvent.serializer())
    }

    private fun deliveries(): List<Pair<String, ServerToClient>> = generateSequence { output.receive(200, "realtime.outbound") }
        .map { decodeEnvelope(it.payload).payloadAs(RealtimeDelivery.serializer()) }
        .map { it.recipientId to WebSocketJson.decodeFromJsonElement(WebSocketJson.serializersModule.serializer<ServerToClient>(), it.event) }
        .toList()

    private fun sendText(userId: String, conversationId: String, batch: String, text: String) = call(
        HttpMethod.POST, "/api/v1/conversations/messages", userId,
        HttpJson.encodeToString(NewMessageRequest.serializer(), NewMessageRequest(conversationId, batch, MessageContentDto.TextMessageDto(text))),
    ).body<NewMessageResponse>()

    @Test
    fun `a direct chat from first message to delivery receipt`() {
        accounts("ann", "bob")
        val chat = call(HttpMethod.POST, "/api/v1/conversations/direct", "ann", """{"userId":"bob"}""").body<ConversationDto>().conversationId
        assertEquals(chat, call(HttpMethod.POST, "/api/v1/conversations/direct", "bob", """{"userId":"ann"}""").body<ConversationDto>().conversationId)

        val sent = sendText("ann", chat, "b1", "hi bob")
        assertEquals(1, sent.originalMessage.seqNo)
        assertEquals(sent.originalMessage.messageId, sendText("ann", chat, "b1", "hi bob").originalMessage.messageId, "resend")
        assertEquals(setOf("ann", "bob"), deliveries().filter { it.second == ChatServerEvents.SyncTrigger }.map { it.first }.toSet())

        assertTrue(chat in call(HttpMethod.POST, "/api/v1/sync/handshake", "bob").body<SyncHandshakeResponse>().conversations)
        val page = call(HttpMethod.POST, "/api/v1/sync/conversation", "bob", """{"conversationId":"$chat","lastSeqNo":0,"loadSize":50}""").body<SyncConversationResponse>()
        assertEquals(listOf(MessageContentDto.TextMessageDto("hi bob")), page.messages.map { it.content })
        assertEquals(listOf(sent.originalMessage.messageId), page.pendingSyncDto.map { it.messageId })
        assertEquals(1, call(HttpMethod.GET, "/api/v1/conversations", "bob").body<ConversationsResponse>().conversations.single { it.conversationId == chat }.unreadCount)

        // Bob reconnects without having acknowledged it: he is asked to.
        publish("realtime.connections", EventTypes.USER_CONNECTION, "bob", UserConnectionEvent("bob", online = true, at = 2_000), UserConnectionEvent.serializer())
        val asked = deliveries().single().second
        assertEquals(ChatServerEvents.DeliveryReceiptRequired(chat, sent.originalMessage.messageId, sent.originalMessage.timestamp), asked)

        call(HttpMethod.POST, "/api/v1/conversations/messages/acks", "bob", """{"conversationId":"$chat","messageId":"${sent.originalMessage.messageId}","type":"DELIVERED"}""")
            .expectStatus().isOk
        assertEquals(listOf("ann" to ChatServerEvents.MessageUpdated(chat, sent.originalMessage.messageId)), deliveries())
        val history = call(HttpMethod.POST, "/api/v1/conversations/messages/history", "ann", """{"conversationId":"$chat","keySeqNo":${Long.MAX_VALUE},"loadSize":10}""")
            .body<MessageHistoryResponse>()
        assertEquals(MessageDeliveryStatusDto.DELIVERED, history.history.single().status)

        call(HttpMethod.GET, "/api/v1/conversations/$chat", "cid").expectStatus().isNotFound
        client.get().uri("/api/v1/conversations").exchange().expectStatus().isUnauthorized
    }

    @Test
    fun `concurrent sends get distinct, gap-free seqNos`() {
        accounts("eve", "fay")
        val chat = call(HttpMethod.POST, "/api/v1/conversations/direct", "eve", """{"userId":"fay"}""").body<ConversationDto>().conversationId

        val seqNos = runBlocking(Dispatchers.IO) {
            (1..20).map { i -> async { sendText(if (i % 2 == 0) "eve" else "fay", chat, "c$i", "m$i").originalMessage.seqNo } }.awaitAll()
        }

        assertEquals((1L..20L).toList(), seqNos.sorted())
        deliveries()
    }

    @Test
    fun `group management leaves system messages`() {
        accounts("gus", "hal", "ida")
        val group = call(HttpMethod.POST, "/api/v1/conversations/group", "gus", """{"title":"Trip","participantIds":["hal","ida"]}""")
            .body<ConversationDto>(HttpStatus.CREATED)
        assertEquals(listOf("gus"), group.admins)

        call(HttpMethod.PATCH, "/api/v1/conversations/${group.conversationId}", "hal", """{"title":"Mine"}""").expectStatus().isForbidden
        call(HttpMethod.PATCH, "/api/v1/conversations/${group.conversationId}", "gus", """{"title":"Holiday"}""").expectStatus().isOk
        call(HttpMethod.DELETE, "/api/v1/conversations/${group.conversationId}/participants/ida", "ida").expectStatus().isOk
        call(HttpMethod.POST, "/api/v1/conversations/${group.conversationId}/participants", "gus", """{"userId":"nobody"}""").expectStatus().isNotFound

        val events = call(HttpMethod.POST, "/api/v1/sync/conversation", "hal", """{"conversationId":"${group.conversationId}","lastSeqNo":0,"loadSize":50}""")
            .body<SyncConversationResponse>().messages.map { (it.content as MessageContentDto.SystemMessageDto).event }
        assertEquals(
            listOf(
                SystemEventDto.UserJoinedDto("gus"), SystemEventDto.UserJoinedDto("hal"), SystemEventDto.UserJoinedDto("ida"),
                SystemEventDto.GroupNameChangedDto("Trip", "Holiday"), SystemEventDto.UserLeftDto("ida"),
            ),
            events,
        )
        call(HttpMethod.GET, "/api/v1/conversations/${group.conversationId}", "ida").expectStatus().isNotFound
        deliveries()
    }
}
