package com.techullurgy.howzapp.server.platform.security

import com.techullurgy.howzapp.server.platform.domain.Actor
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jwt.BadJwtException
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono
import java.time.Instant
import org.springframework.beans.factory.annotation.Autowired

@SpringBootTest(
    classes = [PlatformSecurityTest.TestApp::class],
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = ["howzapp.security.public-paths=/open/**"],
)
@AutoConfigureWebTestClient
class PlatformSecurityTest(@Autowired private val client: WebTestClient) {

    @Configuration
    @EnableAutoConfiguration
    class TestApp {
        /** Accepts the token "valid-<userId>" and rejects everything else. */
        @Bean
        fun jwtDecoder(): ReactiveJwtDecoder = ReactiveJwtDecoder { token ->
            if (!token.startsWith(VALID)) return@ReactiveJwtDecoder Mono.error(BadJwtException("bad token"))
            Mono.just(
                Jwt.withTokenValue(token).header("alg", "none").subject(token.removePrefix(VALID))
                    .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build(),
            )
        }

        @Bean
        fun controller() = TestController()
    }

    @RestController
    class TestController {
        @GetMapping("/me")
        suspend fun me(actor: Actor): String = actor.userId.value

        @GetMapping("/open/ping")
        suspend fun ping(): String = "pong"
    }

    @Test
    fun `a request without a token is rejected`() {
        client.get().uri("/me").exchange().expectStatus().isUnauthorized
    }

    @Test
    fun `a request with an invalid token is rejected`() {
        client.get().uri("/me").headers { it.setBearerAuth("forged") }.exchange().expectStatus().isUnauthorized
    }

    @Test
    fun `the actor is the token subject`() {
        client.get().uri("/me").headers { it.setBearerAuth("${VALID}user-42") }.exchange()
            .expectStatus().isOk
            .expectBody<String>().isEqualTo("user-42")
    }

    @Test
    fun `public paths need no token`() {
        client.get().uri("/open/ping").exchange().expectStatus().isOk
    }

    private companion object {
        const val VALID = "valid-"
    }
}
