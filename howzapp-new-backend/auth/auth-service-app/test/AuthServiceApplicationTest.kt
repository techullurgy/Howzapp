package com.techullurgy.howzapp.server.auth

import com.nimbusds.jose.jwk.JWKSet
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.port.SignInCodeSender
import com.techullurgy.howzapp.server.platform.messaging.decodeEnvelope
import com.techullurgy.howzapp.server.platform.messaging.events.AccountCreatedEvent
import com.techullurgy.howzapp.server.platform.messaging.payloadAs
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.cloud.stream.binder.test.OutputDestination
import org.springframework.cloud.stream.binder.test.TestChannelBinderConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The whole auth service over HTTP: H2 + Flyway for Postgres, the Stream test binder for Kafka. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(TestChannelBinderConfiguration::class, AuthServiceApplicationTest.Codes::class)
class AuthServiceApplicationTest(
    @Autowired private val client: WebTestClient,
    @Autowired private val output: OutputDestination,
    @Autowired private val codes: Codes,
) {
    /** Replaces the log sender so the test can read the code it would have texted. */
    @TestConfiguration
    class Codes {
        val last = ConcurrentHashMap<String, String>()

        @Bean
        @Primary
        fun recordingSender() = SignInCodeSender { phone: PhoneNumber, code -> last[phone.e164] = code }
    }

    private fun post(path: String, json: String) =
        client.post().uri(path).contentType(MediaType.APPLICATION_JSON).bodyValue(json).exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus): T =
        Json { ignoreUnknownKeys = true }.decodeFromString(
            expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty(),
        )

    private fun signIn(phone: String): AuthResponse {
        post("/auth/code/request", """{"phone":"$phone"}""").body<SignInCodeResponse>(HttpStatus.OK)
        val code = assertNotNull(codes.last[phone])
        return post("/auth/code/verify", """{"phone":"$phone","code":"$code"}""").body(HttpStatus.OK)
    }

    @Test
    fun `sign in, refresh, detect reuse and log out`() {
        val first = signIn("+15550000101")
        assertTrue(first.isNewUser)

        val created = decodeEnvelope(assertNotNull(output.receive(2_000, "auth.events")).payload)
        assertEquals("auth.account-created", created.type)
        assertEquals(first.userId, created.payloadAs(AccountCreatedEvent.serializer()).userId)

        val refreshed = post("/auth/refresh", """{"refreshToken":"${first.refreshToken}"}""").body<AuthResponse>(HttpStatus.OK)
        assertEquals(first.userId, refreshed.userId)
        assertNotEquals(first.refreshToken, refreshed.refreshToken)
        assertFalse(refreshed.isNewUser)

        val reuse = post("/auth/refresh", """{"refreshToken":"${first.refreshToken}"}""").body<ApiProblem>(HttpStatus.UNAUTHORIZED)
        assertEquals("auth.refresh_invalid", reuse.code)
        post("/auth/refresh", """{"refreshToken":"${refreshed.refreshToken}"}""").expectStatus().isUnauthorized

        val again = signIn("+15550000101")
        assertFalse(again.isNewUser)
        assertEquals(first.userId, again.userId)
        post("/auth/logout", """{"refreshToken":"${again.refreshToken}"}""").expectStatus().isNoContent
        post("/auth/refresh", """{"refreshToken":"${again.refreshToken}"}""").expectStatus().isUnauthorized
    }

    @Test
    fun `a wrong code is 401 and asking again too soon is 429`() {
        post("/auth/code/request", """{"phone":"+15550000102"}""").expectStatus().isOk

        post("/auth/code/verify", """{"phone":"+15550000102","code":"xxxxxx"}""").expectStatus().isUnauthorized
        val tooSoon = post("/auth/code/request", """{"phone":"+15550000102"}""").body<ApiProblem>(HttpStatus.TOO_MANY_REQUESTS)
        assertEquals("auth.code_resend_too_soon", tooSoon.code)
    }

    @Test
    fun `wrong codes are counted across requests until the code is dropped`() {
        post("/auth/code/request", """{"phone":"+15550000104"}""").expectStatus().isOk
        repeat(4) {
            post("/auth/code/verify", """{"phone":"+15550000104","code":"xxxxxx"}""").expectStatus().isUnauthorized
        }

        post("/auth/code/verify", """{"phone":"+15550000104","code":"xxxxxx"}""").expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
        val code = assertNotNull(codes.last["+15550000104"])
        post("/auth/code/verify", """{"phone":"+15550000104","code":"$code"}""").expectStatus().isEqualTo(HttpStatus.GONE)
    }

    @Test
    fun `access tokens verify against the published key set`() {
        val session = signIn("+15550000103")

        val jwks = client.get().uri("/.well-known/jwks.json").exchange()
            .expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty()
        val key = JWKSet.parse(jwks).keys.single().toRSAKey()
        assertFalse(key.isPrivate)

        val jwt = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build().decode(session.accessToken)
        assertEquals(session.userId, jwt.subject)
        assertEquals("+15550000103", jwt.getClaimAsString("phone_number"))
        assertEquals("https://auth.howzapp", jwt.getClaimAsString("iss"))
    }

    @Test
    fun `everything outside the public routes needs a token`() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk
        client.get().uri("/actuator/prometheus").exchange().expectStatus().isUnauthorized
        client.get().uri("/anything").exchange().expectStatus().isUnauthorized
    }
}
