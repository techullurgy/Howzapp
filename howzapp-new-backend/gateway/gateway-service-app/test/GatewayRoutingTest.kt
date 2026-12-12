package com.techullurgy.howzapp.server.gateway

import com.techullurgy.howzapp.server.gateway.config.GatewayRoutes
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.cloud.gateway.route.RouteLocator
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpHeaders
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import reactor.core.publisher.Mono
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer
import java.time.Instant
import kotlin.test.assertEquals

/** Requests through the real gateway to in-process stand-ins of the services. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(GatewayRoutingTest.FakeTokens::class)
class GatewayRoutingTest(
    @Autowired private val client: WebTestClient,
    @Autowired private val routes: RouteLocator,
) {
    /** Accepts "valid-<userId>" bearer tokens only. */
    @TestConfiguration
    class FakeTokens {
        @Bean
        @Primary
        fun jwtDecoder() = ReactiveJwtDecoder { token ->
            if (!token.startsWith(VALID)) return@ReactiveJwtDecoder Mono.error(BadJwtException("bad token"))
            Mono.just(
                Jwt.withTokenValue(token).header("alg", "none").subject(token.removePrefix(VALID))
                    .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build(),
            )
        }
    }

    private fun get(path: String, token: String? = null) =
        client.get().uri(path).headers { h -> token?.let(h::setBearerAuth) }.exchange()

    private fun WebTestClient.ResponseSpec.answeredBy(): String =
        expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty()

    @Test
    fun `sign-in routes are public and go to auth`() {
        assertEquals("auth /auth/code/request bearer=false", client.post().uri("/auth/code/request").exchange().answeredBy())
        assertEquals("auth /.well-known/jwks.json bearer=false", get("/.well-known/jwks.json").answeredBy())
    }

    @Test
    fun `protected routes need a valid token and never reach the service without one`() {
        get("/me").expectStatus().isUnauthorized
        get("/me", token = "forged").expectStatus().isUnauthorized
        get("/api/v1/status/feed").expectStatus().isUnauthorized
    }

    @Test
    fun `each path reaches its service with the token forwarded`() {
        val token = "${VALID}u1"
        mapOf(
            "/me" to "user",
            "/me/privacy" to "user",
            "/contacts" to "user",
            "/users/query" to "user",
            "/presence/query" to "user",
            "/api/v1/conversations/messages/history" to "conversation",
            "/api/v1/sync/handshake" to "conversation",
            "/api/v1/status/feed" to "status",
            "/signing-url" to "media",
            "/commit" to "media",
        ).forEach { (path, service) ->
            assertEquals("$service $path bearer=true", get(path, token).answeredBy(), path)
        }
    }

    @Test
    fun `unknown paths are not routed`() {
        get("/internal/anything", token = "${VALID}u1").expectStatus().isNotFound
    }

    @Test
    fun `the websocket goes to realtime over ws`() {
        val realtime = routes.routes.filter { it.id == GatewayRoutes.REALTIME }.blockFirst()!!
        assertEquals("ws", realtime.uri.scheme)
    }

    companion object {
        private const val VALID = "valid-"
        private val SERVICES = listOf("auth", "user", "conversation", "status", "media")

        /** One stand-in per service: answers "<service> <path> bearer=<had a token>". */
        private val upstreams: Map<String, DisposableServer> = SERVICES.associateWith { name ->
            HttpServer.create().port(0).handle { request, response ->
                val bearer = request.requestHeaders()[HttpHeaders.AUTHORIZATION]?.startsWith("Bearer ") == true
                response.sendString(Mono.just("$name ${request.fullPath()} bearer=$bearer"))
            }.bindNow()
        }

        @JvmStatic
        @DynamicPropertySource
        fun services(registry: DynamicPropertyRegistry) {
            upstreams.forEach { (name, server) ->
                registry.add("howzapp.gateway.services.$name") { "http://localhost:${server.port()}" }
            }
            registry.add("howzapp.gateway.services.realtime") { "ws://localhost:1" }
        }

        @JvmStatic
        @AfterAll
        fun stopUpstreams() = upstreams.values.forEach(DisposableServer::disposeNow)
    }
}
