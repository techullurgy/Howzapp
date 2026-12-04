package com.techullurgy.howzapp.server.status.controller.rest

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.security.ActorArgumentResolver
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import com.techullurgy.howzapp.server.status.domain.OwnerOnly
import com.techullurgy.howzapp.server.status.domain.StatusNotFound
import com.techullurgy.howzapp.server.status.domain.model.Media
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusContent
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import com.techullurgy.howzapp.server.status.domain.usecase.StatusService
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

class StatusControllerTest {
    private val statuses = mockk<StatusService>(relaxUnitFun = true)
    private val ann = Actor(UserId("ann"))
    private val json = Json { ignoreUnknownKeys = true }
    private val media = Media("m1", "https://cdn/x", null, "image/jpeg", 10, 1, 2)
    private val status = Status(StatusId("s1"), UserId("bob"), StatusContent.Image(media, "hi"), Instant.ofEpochMilli(1_000), Instant.ofEpochMilli(2_000), "b1")
    private val statusDto = StatusDto("s1", "bob", StatusContentDto.ImageStatusDto(MediaDto("m1", "https://cdn/x", null, "image/jpeg", 10, 1, 2), "hi"), 1_000, 2_000)

    private val client: WebTestClient = run {
        val jwt = Jwt.withTokenValue("t").header("alg", "RS256").subject("ann").build()
        val signedIn = WebFilter { exchange, chain ->
            chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(JwtAuthenticationToken(jwt, emptyList())))
        }
        WebTestClient.bindToController(StatusController(statuses))
            .controllerAdvice(ApiExceptionHandler())
            .argumentResolvers { it.addCustomResolver(ActorArgumentResolver()) }
            .webFilter<WebTestClient.ControllerSpec>(signedIn)
            .build()
    }

    private fun post(path: String, body: String) =
        client.post().uri(path).contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.ok(): T =
        json.decodeFromString(expectStatus().isOk.expectBody<String>().returnResult().responseBody.orEmpty())

    private fun WebTestClient.ResponseSpec.problem(status: HttpStatus): String =
        json.decodeFromString<ApiProblem>(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty()).code

    @Test
    fun `feed and create speak the shared DTOs`() {
        coEvery { statuses.feed(ann, Instant.ofEpochMilli(500)) } returns listOf(status)
        coEvery { statuses.create(ann, "b1", StatusContent.Image(media, "hi")) } returns status

        assertEquals(StatusFeedResponse(listOf(statusDto)), post("/api/v1/status/feed", """{"sinceTimestamp":500}""").ok())
        val request = HttpJson.encodeToString(NewStatusRequest.serializer(), NewStatusRequest("b1", statusDto.content))
        assertEquals(NewStatusResponse(statusDto), post("/api/v1/status", request).ok())
    }

    @Test
    fun `views, viewers and delete`() {
        coEvery { statuses.viewers(ann, StatusId("s1")) } returns listOf(StatusView(StatusId("s1"), UserId("bob"), Instant.ofEpochMilli(7)))

        post("/api/v1/status/views", """{"statusId":"s1","ownerId":"bob","viewedAt":42}""").expectStatus().isOk.expectBody().isEmpty
        coVerify { statuses.view(ann, StatusId("s1"), UserId("bob"), Instant.ofEpochMilli(42)) }
        assertEquals(StatusViewersResponse("s1", listOf(StatusViewerDto("bob", 7))), post("/api/v1/status/viewers", """{"statusId":"s1"}""").ok())
        client.delete().uri("/api/v1/status/s1").exchange().expectStatus().isNoContent
        coVerify { statuses.delete(ann, StatusId("s1")) }
    }

    @Test
    fun `errors carry their codes`() {
        coEvery { statuses.viewers(ann, StatusId("s2")) } throws OwnerOnly()
        coEvery { statuses.delete(ann, StatusId("s3")) } throws StatusNotFound()

        assertEquals("status.owner_only", post("/api/v1/status/viewers", """{"statusId":"s2"}""").problem(HttpStatus.FORBIDDEN))
        assertEquals("status.not_found", client.delete().uri("/api/v1/status/s3").exchange().problem(HttpStatus.NOT_FOUND))
        assertEquals("status.id_invalid", post("/api/v1/status/viewers", """{"statusId":""}""").problem(HttpStatus.BAD_REQUEST))
        assertEquals("request.user_id_invalid", post("/api/v1/status/views", """{"statusId":"s1","ownerId":"","viewedAt":1}""").problem(HttpStatus.BAD_REQUEST))
        assertEquals("request.malformed", post("/api/v1/status", """{"localBatchId":"b"}""").problem(HttpStatus.BAD_REQUEST))
    }
}
