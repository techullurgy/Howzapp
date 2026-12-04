package com.techullurgy.howzapp.server.realtime

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.decodeEnvelope
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.serializer
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.cloud.stream.binder.test.InputDestination
import org.springframework.cloud.stream.binder.test.OutputDestination
import org.springframework.cloud.stream.binder.test.TestChannelBinderConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.messaging.support.MessageBuilder
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.web.reactive.socket.CloseStatus
import org.springframework.web.reactive.socket.WebSocketSession
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient
import java.net.URI
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * The whole realtime service on a real port: devices connect over websockets with access tokens signed by a test key,
 * deliveries come in through the Stream test binder (for Kafka) and connection events go out through it. One instance
 * with the in-memory registry (Redis is covered by the data module's contract test in CI).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestChannelBinderConfiguration::class, RealtimeServiceApplicationTest.Tokens::class)
class RealtimeServiceApplicationTest(
    @Autowired private val input: InputDestination,
    @Autowired private val output: OutputDestination,
    @Autowired private val tokens: Tokens,
    @LocalServerPort private val port: Int,
) {
    @TestConfiguration
    class Tokens {
        private val key: RSAKey = RSAKeyGenerator(2048).keyID("test").generate()
        private val encoder = NimbusJwtEncoder(ImmutableJWKSet(JWKSet(key)))

        @Bean
        fun jwtDecoder(): ReactiveJwtDecoder = NimbusReactiveJwtDecoder.withPublicKey(key.toRSAPublicKey()).build()

        fun accessToken(userId: String, validForSeconds: Long = 600): String {
            val claims = JwtClaimsSet.builder().issuer("https://auth.howzapp").subject(userId)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(validForSeconds))
                .build()
            return encoder.encode(JwtEncoderParameters.from(claims)).tokenValue
        }
    }

    /** A connected device: the frames it received and how the connection ended. */
    private class Device {
        val frames = Channel<String>(Channel.UNLIMITED)
        val session = CompletableDeferred<WebSocketSession>()
        val closed = CompletableDeferred<CloseStatus?>()

        suspend fun next(): ServerToClient = withTimeout(5.seconds) {
            WebSocketJson.decodeFromString(WebSocketJson.serializersModule.serializer<ServerToClient>(), frames.receive())
        }

        suspend fun nothingMore() = assertNull(withTimeoutOrNull(300) { frames.receive() })

        suspend fun close() {
            session.await().close().subscribe()
            withTimeout(5.seconds) { closed.await() }
        }
    }

    private val client = ReactorNettyWebSocketClient()

    private suspend fun connect(token: String): Device {
        val device = Device()
        val headers = HttpHeaders().apply { setBearerAuth(token) }
        client.execute(URI("ws://localhost:$port/ws"), headers) { session ->
            device.session.complete(session)
            session.closeStatus().subscribe { device.closed.complete(it) }
            session.receive().doOnNext { device.frames.trySend(it.payloadAsText) }.then()
        }.subscribe({}, { device.closed.completeExceptionally(it) }, { device.closed.complete(null) })
        withTimeout(5.seconds) { device.session.await() }
        return device
    }

    private fun deliver(recipient: String, event: ServerToClient) = input.send(
        MessageBuilder.withPayload(
            EventEnvelope(
                UUID.randomUUID().toString(), EventTypes.DELIVERY, recipient, Instant.now().toEpochMilli(),
                MessagingJson.encodeToJsonElement(
                    RealtimeDelivery.serializer(),
                    RealtimeDelivery(recipient, WebSocketJson.encodeToJsonElement(WebSocketJson.serializersModule.serializer<ServerToClient>(), event)),
                ),
            ).encode(),
        ).build(),
        "realtime.outbound",
    )

    private fun connectionEvent(): UserConnectionEvent? = output.receive(2_000, "realtime.connections")
        ?.let { decodeEnvelope(it.payload) }
        ?.also { assertEquals(EventTypes.USER_CONNECTION, it.type) }
        ?.payloadAs(UserConnectionEvent.serializer())

    private fun noConnectionEvent() = assertNull(output.receive(300, "realtime.connections"))

    @Test
    fun `devices connect, get deliveries and go offline with their last connection`() = runBlocking {
        val phone = connect(tokens.accessToken("ann"))
        assertEquals(ChatServerEvents.SyncTrigger, phone.next())
        assertEquals(StatusServerEvents.SyncTrigger, phone.next())
        val online = assertNotNull(connectionEvent())
        assertEquals("ann" to true, online.userId to online.online)

        val laptop = connect(tokens.accessToken("ann"))
        assertEquals(ChatServerEvents.SyncTrigger, laptop.next())
        assertEquals(StatusServerEvents.SyncTrigger, laptop.next())
        noConnectionEvent()

        val updated = ChatServerEvents.MessageUpdated("c1", "m1")
        deliver("ann", updated)
        deliver("bob", ChatServerEvents.SyncTrigger)
        assertEquals(updated, phone.next())
        assertEquals(updated, laptop.next())
        phone.nothingMore()

        phone.close()
        noConnectionEvent()
        deliver("ann", ChatServerEvents.SyncTrigger)
        assertEquals(ChatServerEvents.SyncTrigger, laptop.next())

        laptop.close()
        val offline = assertNotNull(connectionEvent())
        assertEquals("ann" to false, offline.userId to offline.online)
    }

    @Test
    fun `the connection is closed when its access token expires`() = runBlocking {
        val device = connect(tokens.accessToken("dan", validForSeconds = 2))
        assertEquals("dan", connectionEvent()?.userId)

        val status = withTimeout(10.seconds) { device.closed.await() }

        assertEquals(4001, status?.code)
        assertEquals(false, connectionEvent()?.online)
    }

    @Test
    fun `the upgrade needs a valid token`() {
        WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()
            .get().uri("/ws").header("Upgrade", "websocket").header("Connection", "Upgrade")
            .header("Sec-WebSocket-Version", "13").header("Sec-WebSocket-Key", "dGhlIHNhbXBsZSBub25jZQ==")
            .exchange().expectStatus().isUnauthorized
        WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()
            .get().uri("/ws").headers { it.setBearerAuth("not-a-token") }
            .exchange().expectStatus().isUnauthorized
    }
}
