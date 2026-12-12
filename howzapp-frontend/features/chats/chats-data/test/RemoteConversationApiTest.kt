package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.common.requests.PollOptionEditDto
import com.techullurgy.howzapp.common.requests.EditPollRequest
import com.techullurgy.howzapp.common.requests.ClosePollRequest
import com.techullurgy.howzapp.common.requests.PollVoteRequest
import com.techullurgy.howzapp.common.requests.StarMessageRequest
import com.techullurgy.howzapp.common.requests.DeleteMessageRequest
import com.techullurgy.howzapp.common.requests.EditMessageRequest
import com.techullurgy.howzapp.common.requests.AddParticipantRequest
import com.techullurgy.howzapp.common.requests.UpdateGroupRequest
import com.techullurgy.howzapp.common.requests.CreateGroupRequest
import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.dto.ConversationTypeDto
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.requests.MessageAckRequest
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.SyncConversationRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.core.network.http.NetworkClient
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.TypeToken
import com.techullurgy.howzapp.feature.chats.data.remote.ConversationApiRoutes
import com.techullurgy.howzapp.feature.chats.data.remote.RemoteConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RemoteConversationApiTest {

    /** Records every request and answers from [respond]; exceptions model HTTP/IO failures. */
    private class FakeNetworkClient(
        private val respond: (NetworkRequestParams) -> Any
    ) : NetworkClient {
        val requests = mutableListOf<NetworkRequestParams>()

        override suspend fun <T : Any> execute(params: NetworkRequestParams, typeToken: TypeToken<T>): T {
            requests += params
            @Suppress("UNCHECKED_CAST")
            return respond(params) as T
        }
    }

    private fun api(client: FakeNetworkClient) = RemoteConversationApi(SafeNetworkRequest(client))

    private val NetworkRequestParams.body: Any?
        get() = (this as? NetworkRequestParams.WithBody<*>)?.body

    private fun dto(seqNo: Long) = MessageDto(
        messageId = "msg_$seqNo",
        conversationId = "conv_1",
        seqNo = seqNo,
        senderId = "user_1",
        content = MessageContentDto.TextMessageDto("Msg $seqNo"),
        timestamp = seqNo * 1_000L,
        reactions = emptyList(),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false,
        status = MessageDeliveryStatusDto.SENT,
        isRead = null
    )

    @Test
    fun `when loading history then posts MessageHistoryRequest keyed by seqNo`() = runTest {
        val client = FakeNetworkClient { MessageHistoryResponse("conv_1", listOf(dto(9))) }

        val result = api(client).getMessagesBefore("conv_1", beforeSeqNo = 10L, loadSize = 60)

        assertEquals(listOf(9L), result.getOrThrow().history.map { it.seqNo })
        val request = client.requests.single()
        assertEquals(ConversationApiRoutes.MESSAGE_HISTORY, request.url)
        assertEquals(NetworkRequestMethod.POST, request.method)
        assertEquals(MessageHistoryRequest("conv_1", keySeqNo = 10L, loadSize = 60), request.body)
    }

    @Test
    fun `when handshake succeeds then returns the conversation ids to sync`() = runTest {
        val client = FakeNetworkClient { SyncHandshakeResponse(listOf("conv_1", "conv_2")) }

        assertEquals(listOf("conv_1", "conv_2"), api(client).syncHandshake().getOrThrow())
        assertEquals(ConversationApiRoutes.SYNC_HANDSHAKE, client.requests.single().url)
    }

    @Test
    fun `when fetching a conversation then gets its details and maps members and admins`() = runTest {
        val client = FakeNetworkClient {
            ConversationDto(
                conversationId = "group_1", type = ConversationTypeDto.GROUP, title = "Trip", avatarUrl = null,
                participants = listOf("ann", "bob"), admins = listOf("ann"), createdBy = "ann",
                createdAt = 5_000L, lastSeqNo = 3L, unreadCount = 0
            )
        }

        val group = api(client).fetchConversation("group_1").getOrThrow() as Conversation.Group

        assertEquals("Trip", group.title)
        assertEquals(
            listOf("ann" to GroupParticipantType.ADMIN, "bob" to GroupParticipantType.MEMBER),
            group.participants.map { it.userId to it.type }
        )
        val request = client.requests.single()
        assertEquals("/api/v1/conversations/group_1", request.url)
        assertEquals(NetworkRequestMethod.GET, request.method)
    }

    @Test
    fun `when fetching a direct chat then its peer is the other user`() = runTest {
        val client = FakeNetworkClient {
            ConversationDto(
                conversationId = "conv_1", type = ConversationTypeDto.DIRECT, peerId = "bob",
                participants = listOf("ann", "bob"), createdAt = 0L, lastSeqNo = 0L, unreadCount = 0
            )
        }

        assertEquals(Conversation.Direct("conv_1", "bob"), api(client).fetchConversation("conv_1").getOrThrow())
    }

    @Test
    fun `message actions use their routes and bodies`() = runTest {
        val client = FakeNetworkClient { Unit }
        val api = api(client)

        api.editMessage("c1", "m1", "fixed").getOrThrow()
        api.deleteMessage("c1", "m1").getOrThrow()
        api.starMessage("c1", "m1", starred = true).getOrThrow()
        api.votePoll("c1", "m1", listOf("option_2")).getOrThrow()
        api.deleteMessageForMe("c1", "m1").getOrThrow()
        api.closePoll("c1", "m1").getOrThrow()
        api.editPoll("c1", "m1", "Q", listOf(PollOptionEditDto("a", "A"), PollOptionEditDto(null, "B"))).getOrThrow()

        assertEquals(
            listOf(
                NetworkRequestMethod.PATCH to "/api/v1/conversations/messages",
                NetworkRequestMethod.POST to "/api/v1/conversations/messages/delete",
                NetworkRequestMethod.POST to "/api/v1/conversations/messages/star",
                NetworkRequestMethod.POST to "/api/v1/conversations/messages/poll-vote",
                NetworkRequestMethod.POST to "/api/v1/conversations/messages/delete-for-me",
                NetworkRequestMethod.POST to "/api/v1/conversations/messages/poll-close",
                NetworkRequestMethod.PATCH to "/api/v1/conversations/messages/poll",
            ),
            client.requests.map { it.method to it.url }
        )
        assertEquals(
            listOf(
                EditMessageRequest("c1", "m1", "fixed"),
                DeleteMessageRequest("c1", "m1"),
                StarMessageRequest("c1", "m1", true),
                PollVoteRequest("c1", "m1", listOf("option_2")),
                DeleteMessageRequest("c1", "m1"),
                ClosePollRequest("c1", "m1"),
                EditPollRequest("c1", "m1", "Q", listOf(PollOptionEditDto("a", "A"), PollOptionEditDto(null, "B"))),
            ),
            client.requests.map { it.body }
        )
    }

    @Test
    fun `group calls use their routes and bodies`() = runTest {
        val dto = ConversationDto(
            conversationId = "g1", type = ConversationTypeDto.GROUP, title = "Trip",
            participants = listOf("me", "bob"), admins = listOf("me"), createdAt = 0L, lastSeqNo = 0L, unreadCount = 0
        )
        val client = FakeNetworkClient { params -> if (params.url.endsWith("/participants") || params.method == NetworkRequestMethod.DELETE || "/admins/" in params.url) Unit else dto }
        val api = api(client)

        api.createGroup("Trip", listOf("bob"), "https://cdn/i.jpg").getOrThrow()
        api.updateGroup("g1", title = "New", avatarUrl = null).getOrThrow()
        api.addParticipant("g1", "cid").getOrThrow()
        api.removeParticipant("g1", "cid").getOrThrow()
        api.setAdmin("g1", "bob", admin = true).getOrThrow()
        api.setAdmin("g1", "bob", admin = false).getOrThrow()

        assertEquals(
            listOf(
                NetworkRequestMethod.POST to "/api/v1/conversations/group",
                NetworkRequestMethod.PATCH to "/api/v1/conversations/g1",
                NetworkRequestMethod.POST to "/api/v1/conversations/g1/participants",
                NetworkRequestMethod.DELETE to "/api/v1/conversations/g1/participants/cid",
                NetworkRequestMethod.POST to "/api/v1/conversations/g1/admins/bob",
                NetworkRequestMethod.DELETE to "/api/v1/conversations/g1/admins/bob",
            ),
            client.requests.map { it.method to it.url }
        )
        assertEquals(CreateGroupRequest("Trip", listOf("bob"), "https://cdn/i.jpg"), client.requests[0].body)
        assertEquals(UpdateGroupRequest(title = "New"), client.requests[1].body)
        assertEquals(AddParticipantRequest("cid"), client.requests[2].body)
    }

    @Test
    fun `when syncing a conversation then follows full pages until a short page`() = runTest {
        val client = FakeNetworkClient { params ->
            val request = params.body as SyncConversationRequest
            val start = request.lastSeqNo + 1
            // 100 + 100 + 30 messages after seqNo 0
            val count = if (start <= 200) request.loadSize else 30
            SyncConversationResponse(
                conversationId = request.conversationId,
                messages = (start until start + count).map(::dto),
                pendingSyncDto = emptyList()
            )
        }

        val messages = api(client).syncConversationFromServer("conv_1", lastSeqId = 0L).getOrThrow()

        assertEquals(230, messages.size)
        assertEquals((1L..230L).toList(), messages.map { it.seqNo })
        assertEquals(
            listOf(0L, 100L, 200L),
            client.requests.map { (it.body as SyncConversationRequest).lastSeqNo }
        )
    }

    @Test
    fun `when a sync page fails then the whole sync fails`() = runTest {
        var call = 0
        val client = FakeNetworkClient { params ->
            call++
            if (call == 2) throw HttpException(status = 400, body = "bad cursor")
            val request = params.body as SyncConversationRequest
            SyncConversationResponse(
                conversationId = request.conversationId,
                messages = (1L..100L).map(::dto),
                pendingSyncDto = emptyList()
            )
        }

        val result = api(client).syncConversationFromServer("conv_1", lastSeqId = 0L)

        assertTrue(result.isFailure)
        assertIs<HttpException>(result.exceptionOrNull())
    }

    @Test
    fun `when sending a message then posts NewMessageRequest with batch id and returns the server message`() = runTest {
        val client = FakeNetworkClient { NewMessageResponse(originalMessage = dto(42), localBatchId = "batch_1") }

        val sent = api(client).sendMessage("conv_1", "batch_1", TextMessage("Hello")).getOrThrow()

        assertEquals(42L, sent.seqNo)
        val request = client.requests.single()
        assertEquals(ConversationApiRoutes.SEND_MESSAGE, request.url)
        assertEquals(
            NewMessageRequest(
                conversationId = "conv_1",
                localBatchId = "batch_1",
                messageContent = MessageContentDto.TextMessageDto("Hello")
            ),
            request.body
        )
    }

    @Test
    fun `when sending a message hits a server error then fails without retrying`() = runTest {
        val client = FakeNetworkClient { throw HttpException(status = 503) }

        val result = api(client).sendMessage("conv_1", "batch_1", TextMessage("Hello"))

        assertTrue(result.isFailure)
        // The outbox observer owns retries for sends.
        assertEquals(1, client.requests.size)
    }

    @Test
    fun `when a read retries a transient failure then succeeds`() = runTest {
        var call = 0
        val client = FakeNetworkClient {
            call++
            if (call == 1) throw HttpException(status = 503)
            SyncHandshakeResponse(listOf("conv_1"))
        }

        assertEquals(listOf("conv_1"), api(client).syncHandshake().getOrThrow())
        assertEquals(2, client.requests.size)
    }

    @Test
    fun `when sending acks then maps each ack type`() = runTest {
        val client = FakeNetworkClient { Unit }
        val api: ConversationApi = api(client)

        api.sendPendingMessageAck(PendingMessageAcks("a1", "conv_1", "msg_1", MessageAcks.DeliveryReceipt)).getOrThrow()
        api.sendPendingMessageAck(PendingMessageAcks("a2", "conv_1", "msg_1", MessageAcks.ReadReceipt)).getOrThrow()

        assertEquals(
            listOf(
                MessageAckRequest("conv_1", "msg_1", MessageAckTypeDto.DELIVERED),
                MessageAckRequest("conv_1", "msg_1", MessageAckTypeDto.READ),
            ),
            client.requests.map { it.body }
        )
        assertTrue(client.requests.all { it.url == ConversationApiRoutes.MESSAGE_ACK })
    }
}
