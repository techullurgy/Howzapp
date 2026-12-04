package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageLimits
import com.techullurgy.howzapp.common.dto.PollOptionDto
import com.techullurgy.howzapp.common.requests.ClosePollRequest
import com.techullurgy.howzapp.common.requests.DeleteMessageRequest
import com.techullurgy.howzapp.common.requests.EditMessageRequest
import com.techullurgy.howzapp.common.requests.EditPollRequest
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.PollOptionEditDto
import com.techullurgy.howzapp.common.requests.PollVoteRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Delete for me, poll close / edit and the edit / delete time limits. */
class MessageChangesTest {

    private class TestClock(var now: Long = 1_800_000_000_000) : Clock {
        override fun now(): Long = now
    }

    private suspend fun HttpClient.send(content: MessageContentDto, batch: String) =
        postJson("/api/v1/conversations/messages", ALEX, NewMessageRequest(SeedData.DIRECT_MAYA, batch, content))
            .body<NewMessageResponse>().originalMessage

    private suspend inline fun <reified T> HttpClient.patchJson(url: String, token: String, body: T) = patch(url) {
        bearerAuth(token)
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    private suspend fun HttpClient.latest(token: String, seqNo: Long) =
        postJson("/api/v1/conversations/messages/history", token, MessageHistoryRequest(SeedData.DIRECT_MAYA, seqNo + 1, 1))
            .body<MessageHistoryResponse>().history.single()

    @Test
    fun `edits stop after 15 minutes and deleting for everyone after 2 days, deleting for me hides it from me only`() {
        val clock = TestClock()
        fakeServerTest(clock = clock) { _, client ->
            val message = client.send(MessageContentDto.TextMessageDto("hi"), "b1")
            clock.now += MessageLimits.EDIT_WINDOW_MILLIS + 1
            assertEquals(
                HttpStatusCode.UnprocessableEntity,
                client.patchJson("/api/v1/conversations/messages", ALEX, EditMessageRequest(SeedData.DIRECT_MAYA, message.messageId, "late")).status
            )
            clock.now += MessageLimits.DELETE_FOR_EVERYONE_WINDOW_MILLIS
            assertEquals(
                HttpStatusCode.UnprocessableEntity,
                client.postJson("/api/v1/conversations/messages/delete", ALEX, DeleteMessageRequest(SeedData.DIRECT_MAYA, message.messageId)).status
            )

            assertEquals(
                HttpStatusCode.OK,
                client.postJson("/api/v1/conversations/messages/delete-for-me", MAYA, DeleteMessageRequest(SeedData.DIRECT_MAYA, message.messageId)).status
            )
            val mayas = client.latest(MAYA, message.seqNo)
            assertTrue(mayas.hiddenForMe)
            assertEquals(MessageContentDto.TextMessageDto(""), mayas.content)
            assertEquals(false, client.latest(ALEX, message.seqNo).hiddenForMe)
        }
    }

    @Test
    fun `the sender edits and closes a poll, votes survive an edit and stop at closing`() = fakeServerTest { _, client ->
        val poll = client.send(
            MessageContentDto.PollMessageDto("Lunch?", listOf(PollOptionDto("option_1", "Pizza", emptyList()), PollOptionDto("option_2", "Sushi", emptyList())), false),
            "p1"
        )
        client.postJson("/api/v1/conversations/messages/poll-vote", MAYA, PollVoteRequest(SeedData.DIRECT_MAYA, poll.messageId, listOf("option_1")))

        assertEquals(
            HttpStatusCode.Forbidden,
            client.patchJson("/api/v1/conversations/messages/poll", MAYA, EditPollRequest(SeedData.DIRECT_MAYA, poll.messageId, "Q", listOf(PollOptionEditDto(title = "A"), PollOptionEditDto(title = "B")))).status
        )
        client.patchJson(
            "/api/v1/conversations/messages/poll", ALEX,
            EditPollRequest(SeedData.DIRECT_MAYA, poll.messageId, "Lunch today?", listOf(PollOptionEditDto("option_1", "Pizza!"), PollOptionEditDto(title = "Tacos")))
        )
        val edited = client.latest(ALEX, poll.seqNo)
        val content = edited.content as MessageContentDto.PollMessageDto
        assertEquals("Lunch today?", content.question)
        assertEquals(listOf("option_1" to listOf("u-maya"), "option_3" to emptyList()), content.options.map { it.id to it.voters })
        assertTrue(edited.edited)

        assertEquals(HttpStatusCode.OK, client.postJson("/api/v1/conversations/messages/poll-close", ALEX, ClosePollRequest(SeedData.DIRECT_MAYA, poll.messageId)).status)
        assertTrue((client.latest(MAYA, poll.seqNo).content as MessageContentDto.PollMessageDto).closed)
        assertEquals(
            HttpStatusCode.UnprocessableEntity,
            client.postJson("/api/v1/conversations/messages/poll-vote", MAYA, PollVoteRequest(SeedData.DIRECT_MAYA, poll.messageId, listOf("option_2"))).status
        )
    }
}
