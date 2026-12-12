package com.techullurgy.howzapp.server.media.controller.rest

import com.techullurgy.howzapp.common.responses.SigningUrlResponse
import com.techullurgy.howzapp.server.media.domain.InvalidUploadSize
import com.techullurgy.howzapp.server.media.domain.NotUploaded
import com.techullurgy.howzapp.server.media.domain.UploadNotFound
import com.techullurgy.howzapp.server.media.domain.model.UploadTicket
import com.techullurgy.howzapp.server.media.domain.usecase.UploadService
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.security.ActorArgumentResolver
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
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

class UploadControllerTest {
    private val uploads = mockk<UploadService>(relaxUnitFun = true)
    private val ann = Actor(UserId("ann"))
    private val json = Json { ignoreUnknownKeys = true }

    private val client: WebTestClient = run {
        val jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("ann").build()
        val signedIn = WebFilter { exchange, chain ->
            chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(JwtAuthenticationToken(jwt, emptyList())))
        }
        WebTestClient.bindToController(UploadController(uploads))
            .controllerAdvice(ApiExceptionHandler())
            .argumentResolvers { it.addCustomResolver(ActorArgumentResolver()) }
            .webFilter<WebTestClient.ControllerSpec>(signedIn)
            .build()
    }

    private fun problem(spec: WebTestClient.ResponseSpec, status: HttpStatus): ApiProblem =
        json.decodeFromString(spec.expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    @Test
    fun `a signing url for the announced size`() {
        coEvery { uploads.start(ann, 1234) } returns UploadTicket("https://s3/put", "https://cdn/uploads/x", Instant.EPOCH)

        val body = client.get().uri("/signing-url?sizeBytes=1234").exchange()
            .expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty()

        assertEquals(SigningUrlResponse("https://s3/put", "https://cdn/uploads/x"), json.decodeFromString(body))
    }

    @Test
    fun `missing or malformed sizes are 400`() {
        coEvery { uploads.start(ann, null) } throws InvalidUploadSize(10)

        assertEquals("media.size_invalid", problem(client.get().uri("/signing-url").exchange(), HttpStatus.BAD_REQUEST).code)
        assertEquals(HttpStatus.BAD_REQUEST.value(), client.get().uri("/signing-url?sizeBytes=ten").exchange().expectBody<String>().returnResult().status.value())
    }

    @Test
    fun `commit takes the public url and answers 200 without a body`() {
        client.post().uri("/commit").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"publicUrl":"https://cdn/uploads/x"}""")
            .exchange().expectStatus().isOk.expectBody().isEmpty

        coVerify { uploads.commit(ann, "https://cdn/uploads/x") }
    }

    @Test
    fun `commit errors carry their codes`() {
        coEvery { uploads.commit(ann, "https://cdn/missing") } throws UploadNotFound()
        coEvery { uploads.commit(ann, "https://cdn/early") } throws NotUploaded()

        fun commit(url: String) = client.post().uri("/commit").contentType(MediaType.APPLICATION_JSON).bodyValue("""{"publicUrl":"$url"}""").exchange()

        assertEquals("media.upload_not_found", problem(commit("https://cdn/missing"), HttpStatus.NOT_FOUND).code)
        assertEquals("media.not_uploaded", problem(commit("https://cdn/early"), HttpStatus.CONFLICT).code)
        assertEquals("request.malformed", problem(client.post().uri("/commit").contentType(MediaType.APPLICATION_JSON).bodyValue("{}").exchange(), HttpStatus.BAD_REQUEST).code)
    }
}
