package com.techullurgy.howzapp.server.user

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.server.platform.messaging.EventEnvelope
import com.techullurgy.howzapp.server.platform.messaging.MessagingJson
import com.techullurgy.howzapp.server.platform.messaging.decodeEnvelope
import com.techullurgy.howzapp.server.platform.messaging.encode
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.ContactChangedEvent
import com.techullurgy.howzapp.server.platform.messaging.events.EventTypes
import com.techullurgy.howzapp.server.platform.messaging.events.RealtimeDelivery
import com.techullurgy.howzapp.server.platform.messaging.events.UserConnectionEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import kotlinx.serialization.KSerializer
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The whole user service: HTTP with access tokens signed by a test key (standing in for auth's JWKS), H2 + Flyway for
 * Postgres, and the Stream test binder for Kafka (account and connection events in; contact events and realtime
 * deliveries out).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(TestChannelBinderConfiguration::class, UserServiceApplicationTest.Tokens::class)
class UserServiceApplicationTest(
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

        fun accessToken(userId: String, phone: String?): String {
            val claims = JwtClaimsSet.builder().issuer("https://auth.howzapp").subject(userId)
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .apply { if (phone != null) claim("phone_number", phone) }
                .build()
            return encoder.encode(JwtEncoderParameters.from(claims)).tokenValue
        }
    }

    private val json = Json { ignoreUnknownKeys = true }

    private fun call(method: HttpMethod, path: String, userId: String, body: String? = null, phone: String? = null) =
        client.method(method).uri(path)
            .headers { it.setBearerAuth(tokens.accessToken(userId, phone)) }
            .contentType(MediaType.APPLICATION_JSON)
            .apply { if (body != null) bodyValue(body) }
            .exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus = HttpStatus.OK): T =
        json.decodeFromString(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    private fun <T> publish(destination: String, type: String, key: String, payload: T, serializer: KSerializer<T>) = input.send(
        MessageBuilder.withPayload(
            EventEnvelope(UUID.randomUUID().toString(), type, key, Instant.now().toEpochMilli(), MessagingJson.encodeToJsonElement(serializer, payload)).encode(),
        ).build(),
        destination,
    )

    private fun accountCreated(userId: String, phone: String) =
        publish("auth.events", EventTypes.ACCOUNT_CREATED, userId, AccountCreatedEvent(userId, phone, 1_000), AccountCreatedEvent.serializer())

    /** Everything sent to the realtime service so far, as (recipient, websocket event). */
    private fun deliveries(): List<Pair<String, ServerToClient>> = generateSequence { output.receive(200, "realtime.outbound") }
        .map { decodeEnvelope(it.payload).payloadAs(RealtimeDelivery.serializer()) }
        .map { it.recipientId to WebSocketJson.decodeFromJsonElement(WebSocketJson.serializersModule.serializer<ServerToClient>(), it.event) }
        .toList()

    @Test
    fun `accounts become users, contacts are kept and presence reaches the audience`() {
        accountCreated("ann", "+15550000201")
        accountCreated("bob", "+15550000202")
        accountCreated("bob", "+15550000202") // redelivered: no harm

        assertEquals(UserDto("ann", "+15550000201"), call(HttpMethod.GET, "/me", "ann").body<UserDto>())
        assertEquals("Ann", call(HttpMethod.PATCH, "/me/profile", "ann", """{"displayName":"Ann"}""").body<UserDto>().displayName)

        // Ann adds Bob: Bob is told nothing yet, Ann's other devices refetch contacts, status learns of the change.
        assertEquals("bob", call(HttpMethod.POST, "/contacts", "ann", """{"phone":"+15550000202"}""").body<UserDto>().userId)
        assertEquals(listOf("bob"), call(HttpMethod.GET, "/contacts", "ann").body<ContactsResponse>().contacts.map { it.userId })
        val added = decodeEnvelope(assertNotNull(output.receive(2_000, "user.events")).payload)
        assertEquals(EventTypes.CONTACT_ADDED, added.type)
        assertEquals(ContactChangedEvent("ann", "bob", added.payloadAs(ContactChangedEvent.serializer()).at), added.payloadAs(ContactChangedEvent.serializer()))
        assertTrue("ann" to UserServerEvents.ContactsSyncTrigger in deliveries())

        // Ann comes online: Bob (who Ann has as a contact) hears about it and sees it when asking.
        publish("realtime.connections", EventTypes.USER_CONNECTION, "ann", UserConnectionEvent("ann", online = true, at = 5_000), UserConnectionEvent.serializer())
        assertTrue("bob" to PresenceServerEvents.PresenceChanged("ann", PresenceStateDto.ONLINE) in deliveries())
        val presence = call(HttpMethod.POST, "/presence/query", "bob", """{"targetUserIds":["ann"]}""").body<PresenceQueryResponse>()
        assertEquals(PresenceStateDto.ONLINE, presence.presences.single().state)

        // Ann renames: Bob gets the new profile pushed.
        call(HttpMethod.PATCH, "/me/profile", "ann", """{"displayName":"Annie"}""").expectStatus().isOk
        val pushed = deliveries().filter { it.first == "bob" }.map { it.second }.filterIsInstance<UserServerEvents.UserUpdated>()
        assertEquals("Annie", pushed.last().user.displayName)

        call(HttpMethod.DELETE, "/contacts/bob", "ann").expectStatus().isNoContent
        assertEquals(EventTypes.CONTACT_REMOVED, decodeEnvelope(assertNotNull(output.receive(2_000, "user.events")).payload).type)
    }

    @Test
    fun `me creates the user from the token when the account event has not arrived yet`() {
        val me = call(HttpMethod.GET, "/me", "cid", phone = "+15550000203").body<UserDto>()
        assertEquals(UserDto("cid", "+15550000203"), me)

        accountCreated("cid", "+15550000203") // arrives late: no harm
        assertNull(call(HttpMethod.GET, "/me", "cid").body<UserDto>().displayName)
    }

    @Test
    fun `everything needs a token except health`() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk
        client.get().uri("/me").exchange().expectStatus().isUnauthorized
        client.post().uri("/users/query").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"userIds":[]}""").exchange()
            .expectStatus().isUnauthorized
    }
}
