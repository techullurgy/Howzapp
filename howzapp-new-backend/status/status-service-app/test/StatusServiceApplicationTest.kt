package com.techullurgy.howzapp.server.status

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.decodeEnvelope
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import kotlinx.serialization.json.Json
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

/**
 * The whole status service: HTTP with access tokens signed by a test key, H2 + Flyway for Postgres, and the Stream test
 * binder for Kafka (contact events in, realtime deliveries out).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(TestChannelBinderConfiguration::class, StatusServiceApplicationTest.Tokens::class)
class StatusServiceApplicationTest(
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

        fun accessToken(userId: String): String {
            val claims = JwtClaimsSet.builder().issuer("https://auth.howzapp").subject(userId)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build()
            return encoder.encode(JwtEncoderParameters.from(claims)).tokenValue
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val eventSerializer = WebSocketJson.serializersModule.serializer<ServerToClient>()

    private fun contact(type: String, owner: String, contact: String) = input.send(
        MessageBuilder.withPayload(
            EventEnvelope(
                UUID.randomUUID().toString(), type, owner, Instant.now().toEpochMilli(),
                MessagingJson.encodeToJsonElement(ContactChangedEvent.serializer(), ContactChangedEvent(owner, contact, 1)),
            ).encode(),
        ).build(),
        "user.events",
    )

    private fun mutual(a: String, b: String) {
        contact(EventTypes.CONTACT_ADDED, a, b)
        contact(EventTypes.CONTACT_ADDED, b, a)
    }

    /** Everything sent to the realtime service so far, as (recipient, websocket event). */
    private fun deliveries(): List<Pair<String, ServerToClient>> = generateSequence { output.receive(200, "realtime.outbound") }
        .map { decodeEnvelope(it.payload).payloadAs(RealtimeDelivery.serializer()) }
        .map { it.recipientId to WebSocketJson.decodeFromString(eventSerializer, it.event.toString()) }
        .toList()

    private fun post(user: String, path: String, body: String) = client.post().uri(path)
        .headers { it.setBearerAuth(tokens.accessToken(user)) }
        .contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.ok(): T =
        json.decodeFromString(expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty())

    private fun feed(user: String): List<String> =
        post(user, "/api/v1/status/feed", """{"sinceTimestamp":0}""").ok<StatusFeedResponse>().statuses.map { it.statusId }

    @Test
    fun `post, see, view, list viewers, delete`() {
        mutual("ann", "bob")
        contact(EventTypes.CONTACT_ADDED, "ann", "cid")
        deliveries()

        val request = HttpJson.encodeToString(NewStatusRequest.serializer(), NewStatusRequest("batch-1", StatusContentDto.TextStatusDto("hello", 0xFF00FF00)))
        val status = post("ann", "/api/v1/status", request).ok<NewStatusResponse>().status
        assertEquals(status, post("ann", "/api/v1/status", request).ok<NewStatusResponse>().status, "retry")
        assertEquals(status.createdAt + 24 * 3_600_000, status.expiresAt)
        assertEquals(setOf("ann" to StatusServerEvents.SyncTrigger, "bob" to StatusServerEvents.SyncTrigger), deliveries().toSet())

        assertEquals(listOf(status.statusId), feed("ann"))
        assertEquals(listOf(status.statusId), feed("bob"))
        assertEquals(emptyList(), feed("cid"))

        post("bob", "/api/v1/status/views", """{"statusId":"${status.statusId}","ownerId":"ann","viewedAt":${status.createdAt + 5}}""")
            .expectStatus().isOk
        post("bob", "/api/v1/status/views", """{"statusId":"${status.statusId}","ownerId":"ann","viewedAt":${status.createdAt + 9}}""")
            .expectStatus().isOk
        post("cid", "/api/v1/status/views", """{"statusId":"${status.statusId}","ownerId":"ann","viewedAt":1}""")
            .expectStatus().isNotFound
        assertEquals(listOf("ann" to StatusServerEvents.StatusViewed(status.statusId, "bob", status.createdAt + 5)), deliveries())

        val viewers = post("ann", "/api/v1/status/viewers", """{"statusId":"${status.statusId}"}""").ok<StatusViewersResponse>()
        assertEquals(listOf("bob"), viewers.viewers.map { it.userId })
        post("bob", "/api/v1/status/viewers", """{"statusId":"${status.statusId}"}""").expectStatus().isForbidden

        client.delete().uri("/api/v1/status/${status.statusId}").headers { it.setBearerAuth(tokens.accessToken("ann")) }
            .exchange().expectStatus().isNoContent
        assertEquals(emptyList(), feed("bob"))
        assertEquals(setOf("ann", "bob"), deliveries().map { it.first }.toSet())
    }

    @Test
    fun `becoming mutual contacts resyncs both, the limits are enforced, a token is needed`() {
        deliveries()
        mutual("dan", "eve")
        assertEquals(setOf("dan" to StatusServerEvents.SyncTrigger, "eve" to StatusServerEvents.SyncTrigger), deliveries().toSet())

        val tooLong = HttpJson.encodeToString(NewStatusRequest.serializer(), NewStatusRequest("b", StatusContentDto.TextStatusDto("x".repeat(701), 0)))
        post("dan", "/api/v1/status", tooLong).expectStatus().isBadRequest
        client.post().uri("/api/v1/status/feed").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"sinceTimestamp":0}""")
            .exchange().expectStatus().isUnauthorized
    }
}
