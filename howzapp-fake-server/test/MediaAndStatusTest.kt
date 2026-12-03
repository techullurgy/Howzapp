package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.requests.StatusFeedRequest
import com.techullurgy.howzapp.common.requests.StatusViewRequest
import com.techullurgy.howzapp.common.requests.StatusViewersRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.fakeserver.media.SigningUrlResponse
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.client.call.body
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaAndStatusTest {

    @Test
    fun `uploads go signing url, put, commit and are then served`() = fakeServerTest { _, client ->
        val signing = client.get("/signing-url?sizeBytes=5") { bearerAuth(ALEX) }.body<SigningUrlResponse>()
        assertTrue(signing.presignedUrl.startsWith("http://localhost/upload/"))

        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        val put = client.put(signing.presignedUrl.removePrefix("http://localhost")) {
            contentType(ContentType.Image.JPEG)
            setBody(bytes)
        }
        assertEquals(HttpStatusCode.OK, put.status)
        val commit = client.post("/commit") {
            bearerAuth(ALEX)
            setBody("""{"publicUrl":"${signing.publicUrl}"}""")
        }
        assertEquals(HttpStatusCode.OK, commit.status)

        val served = client.get(signing.publicUrl.removePrefix("http://localhost"))
        assertEquals(ContentType.Image.JPEG, served.contentType())
        assertContentEquals(bytes, served.bodyAsBytes())

        assertEquals(HttpStatusCode.Unauthorized, client.get("/signing-url").status)
        assertEquals(HttpStatusCode.NotFound, client.put(signing.presignedUrl.removePrefix("http://localhost")) { setBody(bytes) }.status)
    }

    @Test
    fun `sample media is served with ranges and missing samples answer 404`() = fakeServerTest { _, client ->
        val full = client.get("/media/message_pic_1")
        assertEquals(HttpStatusCode.OK, full.status)
        assertEquals(ContentType.Image.PNG, full.contentType())

        val partial = client.get("/media/message_pic_1") { header(HttpHeaders.Range, "bytes=0-3") }
        assertEquals(HttpStatusCode.PartialContent, partial.status)
        assertEquals(4, partial.bodyAsBytes().size)

        assertEquals(HttpStatusCode.NotFound, client.get("/media/message_video_9").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/media/..%2Fsecret").status)
        assertEquals(HttpStatusCode.OK, client.get("/media/sample_document_1").status)
    }

    @Test
    fun `status feed hides expired and non-contact statuses, views reach the owner`() = fakeServerTest { _, client ->
        val feed = client.postJson("/api/v1/status/feed", ALEX, StatusFeedRequest(0)).body<StatusFeedResponse>().statuses
        val owners = feed.map { it.userId }.toSet()
        assertEquals(setOf("u-alex", "u-maya", "u-liam", "u-sofia", "u-noah", "u-emma"), owners)
        assertFalse(feed.any { (it.content as? StatusContentDto.TextStatusDto)?.text?.startsWith("Expired") == true })
        assertTrue(feed.all { it.expiresAt - it.createdAt == 24 * 60 * 60 * 1000L })

        client.webSocket("/ws", request = { bearerAuth(ALEX) }) {
            val request = NewStatusRequest("status-batch", StatusContentDto.TextStatusDto("Hello status", 0xFF000000))
            val created = client.postJson("/api/v1/status", ALEX, request).body<NewStatusResponse>().status
            val again = client.postJson("/api/v1/status", ALEX, request).body<NewStatusResponse>().status
            assertEquals(created.statusId, again.statusId)

            client.postJson("/api/v1/status/views", MAYA, StatusViewRequest(created.statusId, "u-alex", 1234L))
            val viewed = awaitEvent<StatusServerEvents.StatusViewed>()
            assertEquals("u-maya", viewed.viewerId)
            client.postJson("/api/v1/status/views", MAYA, StatusViewRequest(created.statusId, "u-alex", 9999L))

            val viewers = client.postJson("/api/v1/status/viewers", ALEX, StatusViewersRequest(created.statusId))
                .body<StatusViewersResponse>().viewers
            assertEquals(listOf(1234L), viewers.map { it.viewedAt })
            assertEquals(HttpStatusCode.Forbidden, client.postJson("/api/v1/status/viewers", MAYA, StatusViewersRequest(created.statusId)).status)
        }

        val tooLong = NewStatusRequest("b2", StatusContentDto.TextStatusDto("x".repeat(701), 0))
        assertEquals(HttpStatusCode.BadRequest, client.postJson("/api/v1/status", ALEX, tooLong).status)
    }

    @Test
    fun `simulated peers read, reply and watch statuses`() = fakeServerTest(simulatePeers = true) { _, client ->
        val sent = client.postJson(
            "/api/v1/conversations/messages", ALEX,
            NewMessageRequest(SeedData.DIRECT_LIAM, "sim-1", MessageContentDto.TextMessageDto("Are you there?")),
        ).body<NewMessageResponse>().originalMessage

        var history = emptyList<MessageDto>()
        var attempts = 0
        while (attempts++ < 200) {
            history = client.postJson("/api/v1/conversations/messages/history", ALEX, MessageHistoryRequest(SeedData.DIRECT_LIAM, Long.MAX_VALUE, 2))
                .body<MessageHistoryResponse>().history
            if (history.first().senderId == "u-liam") break
            delay(25)
        }
        assertEquals("u-liam", history.first().senderId)
        assertEquals(sent.messageId, history[1].messageId)
        assertEquals(MessageDeliveryStatusDto.READ, history[1].status)

        client.webSocket("/ws", request = { bearerAuth(ALEX) }) {
            client.postJson("/api/v1/status", ALEX, NewStatusRequest("sim-status", StatusContentDto.TextStatusDto("Watch me", 0)))
            awaitEvent<StatusServerEvents.StatusViewed>()
        }
    }
}
