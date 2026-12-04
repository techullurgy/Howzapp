package com.techullurgy.howzapp.server.media

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.techullurgy.howzapp.common.responses.SigningUrlResponse
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import io.netty.handler.codec.http.HttpResponseStatus
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.reactive.function.client.WebClient
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer
import java.net.URI
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The whole media service: HTTP with access tokens signed by a test key, H2 + Flyway for Postgres, and a stand-in S3
 * endpoint (path-style `PUT` / `HEAD` / `DELETE`, no signature check) that the presigned urls point at.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Import(MediaServiceApplicationTest.Tokens::class)
class MediaServiceApplicationTest(
    @Autowired private val client: WebTestClient,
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

    companion object {
        /** Stored objects by `bucket/key`, with the request headers the client's PUT carried. */
        private val objects = ConcurrentHashMap<String, Long>()
        private val putHeaders = ConcurrentHashMap<String, String>()

        private val s3: DisposableServer = HttpServer.create().port(0).route { routes ->
            routes.put("/{bucket}/**") { request, response ->
                putHeaders["content-type"] = request.requestHeaders()["Content-Type"].orEmpty()
                putHeaders["query"] = URI(request.uri()).rawQuery.orEmpty()
                request.receive().aggregate().asByteArray().defaultIfEmpty(ByteArray(0)).flatMap { bytes ->
                    objects[request.path()] = bytes.size.toLong()
                    response.status(HttpResponseStatus.OK).send().then()
                }
            }
            routes.head("/{bucket}/**") { request, response ->
                val size = objects[request.path()]
                if (size == null) response.status(HttpResponseStatus.NOT_FOUND).send()
                else response.header("Content-Length", size.toString()).send()
            }
            routes.delete("/{bucket}/**") { request, response ->
                objects.remove(request.path())
                response.status(HttpResponseStatus.NO_CONTENT).send()
            }
        }.bindNow()

        @JvmStatic
        @DynamicPropertySource
        fun s3Endpoint(registry: DynamicPropertyRegistry) {
            registry.add("howzapp.media.endpoint") { "http://localhost:${s3.port()}" }
        }

        @JvmStatic
        @AfterAll
        fun stopS3() = s3.disposeNow()
    }

    private val json = Json { ignoreUnknownKeys = true }

    private fun signingUrl(user: String, size: Long): SigningUrlResponse = json.decodeFromString(
        client.get().uri("/signing-url?sizeBytes=$size").headers { it.setBearerAuth(tokens.accessToken(user)) }
            .exchange().expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty(),
    )

    private fun commit(user: String, publicUrl: String) = client.post().uri("/commit")
        .headers { it.setBearerAuth(tokens.accessToken(user)) }
        .contentType(MediaType.APPLICATION_JSON).bodyValue("""{"publicUrl":"$publicUrl"}""")
        .exchange()

    private fun problemCode(spec: WebTestClient.ResponseSpec, status: HttpStatus): String =
        json.decodeFromString<ApiProblem>(spec.expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty()).code

    /** The client's `PUT` (as `KtorFileUploadClient` sends it). */
    private fun upload(presignedUrl: String, bytes: ByteArray) {
        WebClient.create().put().uri(URI(presignedUrl)).contentType(MediaType.APPLICATION_OCTET_STREAM).bodyValue(bytes)
            .retrieve().toBodilessEntity().block()
    }

    @Test
    fun `sign, upload straight to storage, commit`() {
        val ticket = signingUrl("ann", 5)
        assertTrue(ticket.presignedUrl.startsWith("http://localhost:${s3.port()}/media/uploads/"))
        assertTrue(ticket.publicUrl.matches(Regex("https://cdn\\.howzapp\\.test/uploads/[0-9a-f]{32}")))

        assertEquals("media.not_uploaded", problemCode(commit("ann", ticket.publicUrl), HttpStatus.CONFLICT))
        upload(ticket.presignedUrl, "hello".toByteArray())
        assertEquals("application/octet-stream", putHeaders["content-type"])
        assertTrue(putHeaders["query"].orEmpty().contains("X-Amz-Signature="))

        assertEquals("media.upload_not_found", problemCode(commit("bob", ticket.publicUrl), HttpStatus.NOT_FOUND))
        commit("ann", ticket.publicUrl).expectStatus().isOk.expectBody().isEmpty
        commit("ann", ticket.publicUrl).expectStatus().isOk
    }

    @Test
    fun `a file of another size is refused and removed`() {
        val ticket = signingUrl("cid", 3)
        upload(ticket.presignedUrl, "four".toByteArray())

        assertEquals("media.size_mismatch", problemCode(commit("cid", ticket.publicUrl), HttpStatus.UNPROCESSABLE_CONTENT))
        assertEquals("media.not_uploaded", problemCode(commit("cid", ticket.publicUrl), HttpStatus.CONFLICT))
    }

    @Test
    fun `sizes are checked and a token is needed`() {
        assertEquals(
            "media.size_invalid",
            problemCode(client.get().uri("/signing-url?sizeBytes=${300L * 1024 * 1024}").headers { it.setBearerAuth(tokens.accessToken("ann")) }.exchange(), HttpStatus.BAD_REQUEST),
        )
        client.get().uri("/signing-url?sizeBytes=5").exchange().expectStatus().isUnauthorized
        client.post().uri("/commit").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"publicUrl":"x"}""").exchange().expectStatus().isUnauthorized
    }
}
