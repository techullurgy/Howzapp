package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.ParticipantInfo
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageReaction
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollOption
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import com.techullurgy.howzapp.feature.chats.domain.impl.FakeUserLookup
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ConversationsSyncWithServerTaskTest {

    private val conv1 = Conversation.Direct("conv_1", "peer_1")
    private val conv2 = Conversation.Direct("conv_2", "peer_2")

    private fun group(vararg members: String) = Conversation.Group(
        conversationId = "group_1",
        title = "Weekend Trip",
        avatarUrl = null,
        createdAt = Instant.fromEpochMilliseconds(0),
        participants = members.mapIndexed { i, id ->
            ParticipantInfo(id, Instant.fromEpochMilliseconds(0), if (i == 0) GroupParticipantType.ADMIN else GroupParticipantType.MEMBER)
        }
    )

    private fun message(
        convId: String,
        msgId: String,
        seqNo: Long,
        sender: String = "u1",
        content: MessageContent = TextMessage("Msg $msgId"),
        reactions: List<MessageReaction> = emptyList(),
    ) = ConversationMessage(
        id = ConversationMessageId(msgId),
        conversationId = ConversationId(convId),
        seqNo = seqNo,
        senderId = UserId(sender),
        content = content,
        timestamp = Instant.fromEpochMilliseconds(seqNo * 1000L),
        status = MessageDeliveryStatus.DELIVERED,
        reactions = reactions,
    )

    private fun saveTask() = mock<SaveMessagesToLocalDatabaseTask> {
        everySuspend { invoke(any(), any()) } returns Unit
    }

    @Test
    fun `when syncHandshake succeeds then syncs all conversations with last seqNo or -1 fallback and saves messages`() = runTest {
        val m1 = message("conv_1", "m1", 6L)
        val m2 = message("conv_2", "m2", 1L)

        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1", "conv_2"))
            everySuspend { findConversation("conv_1") } returns conv1
            everySuspend { findConversation("conv_2") } returns conv2
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 5L
            everySuspend { obtainLastMessageSeqNo("conv_2") } returns null
            everySuspend { syncConversationFromServer("conv_1", 5L) } returns Result.success(listOf(m1))
            everySuspend { syncConversationFromServer("conv_2", -1L) } returns Result.success(listOf(m2))
        }
        val saveTask = saveTask()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup()).invoke()

        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv1, listOf(m1)) }
        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv2, listOf(m2)) }
        verifySuspend(VerifyMode.not) { repo.fetchConversationFromServer(any()) }
    }

    @Test
    fun `when syncHandshake fails then does not sync any conversation`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.failure(RuntimeException("Handshake failed"))
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup()).invoke()

        verifySuspend(VerifyMode.not) { repo.obtainLastMessageSeqNo(any()) }
        verifySuspend(VerifyMode.not) { repo.syncConversationFromServer(any(), any()) }
        verifySuspend(VerifyMode.not) { saveTask.invoke(any(), any()) }
    }

    @Test
    fun `when one conversation sync fails then other conversations still save messages`() = runTest {
        val m2 = message("conv_2", "m2", 1L)

        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1", "conv_2"))
            everySuspend { findConversation("conv_1") } returns conv1
            everySuspend { findConversation("conv_2") } returns conv2
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 5L
            everySuspend { obtainLastMessageSeqNo("conv_2") } returns 10L
            everySuspend { syncConversationFromServer("conv_1", 5L) } returns Result.failure(RuntimeException("Sync error"))
            everySuspend { syncConversationFromServer("conv_2", 10L) } returns Result.success(listOf(m2))
        }
        val saveTask = saveTask()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup()).invoke()

        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv2, listOf(m2)) }
    }

    @Test
    fun `a known conversation without new messages stores nothing`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1"))
            everySuspend { findConversation("conv_1") } returns conv1
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 5L
            everySuspend { syncConversationFromServer("conv_1", 5L) } returns Result.success(emptyList())
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup()).invoke()

        verifySuspend(VerifyMode.not) { saveTask.invoke(any(), any()) }
        verifySuspend(VerifyMode.not) { repo.fetchConversationFromServer(any()) }
    }

    @Test
    fun `an unknown direct chat is fetched, its peer stored, and saved even without messages`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_new"))
            everySuspend { findConversation("conv_new") } returns null
            everySuspend { obtainLastMessageSeqNo("conv_new") } returns null
            everySuspend { syncConversationFromServer("conv_new", -1L) } returns Result.success(emptyList())
            everySuspend { fetchConversationFromServer("conv_new") } returns Result.success(Conversation.Direct("conv_new", "peer_9"))
        }
        val saveTask = saveTask()
        val users = FakeUserLookup()

        ConversationsSyncWithServerTask(repo, saveTask, users).invoke()

        assertTrue(listOf(UserId("peer_9")) in users.requested)
        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(Conversation.Direct("conv_new", "peer_9"), emptyList()) }
    }

    @Test
    fun `an unknown group is saved with its messages once every member is stored`() = runTest {
        val m1 = message("group_1", "m1", 1L, sender = "ann")
        val group = group("ann", "bob", "cid")
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("group_1"))
            everySuspend { findConversation("group_1") } returns null
            everySuspend { obtainLastMessageSeqNo("group_1") } returns null
            everySuspend { syncConversationFromServer("group_1", -1L) } returns Result.success(listOf(m1))
            everySuspend { fetchConversationFromServer("group_1") } returns Result.success(group)
        }
        val saveTask = saveTask()
        val users = FakeUserLookup()

        ConversationsSyncWithServerTask(repo, saveTask, users).invoke()

        assertEquals(listOf(UserId("ann"), UserId("bob"), UserId("cid")), users.requested.first())
        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(group, listOf(m1)) }
    }

    @Test
    fun `an unknown group is skipped while a member can't be stored, or its details can't be fetched`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("group_1", "conv_new"))
            everySuspend { findConversation(any()) } returns null
            everySuspend { obtainLastMessageSeqNo(any()) } returns null
            everySuspend { syncConversationFromServer(any(), any()) } returns Result.success(emptyList())
            everySuspend { fetchConversationFromServer("group_1") } returns Result.success(group("ann", "bob"))
            everySuspend { fetchConversationFromServer("conv_new") } returns Result.failure(RuntimeException("offline"))
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup(unreachable = setOf("bob"))).invoke()

        verifySuspend(VerifyMode.not) { saveTask.invoke(any(), any()) }
    }

    @Test
    fun `a group event refreshes the stored group, falling back to the stored one when the fetch fails`() = runTest {
        val joined = message("group_1", "m2", 2L, sender = "ann", content = SystemMessage(SystemEvent.UserJoined(UserId("dan"))))
        val stored = group("ann", "bob")
        val updated = group("ann", "bob", "dan")
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("group_1"))
            everySuspend { findConversation("group_1") } returns stored
            everySuspend { obtainLastMessageSeqNo("group_1") } returns 1L
            everySuspend { syncConversationFromServer("group_1", 1L) } returns Result.success(listOf(joined))
            everySuspend { fetchConversationFromServer("group_1") } returns Result.success(updated)
        }
        val saveTask = saveTask()

        ConversationsSyncWithServerTask(repo, saveTask, FakeUserLookup()).invoke()
        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(updated, listOf(joined)) }

        val offline = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("group_1"))
            everySuspend { findConversation("group_1") } returns stored
            everySuspend { obtainLastMessageSeqNo("group_1") } returns 1L
            everySuspend { syncConversationFromServer("group_1", 1L) } returns Result.success(listOf(joined))
            everySuspend { fetchConversationFromServer("group_1") } returns Result.failure(RuntimeException("offline"))
        }
        val offlineSave = saveTask()
        ConversationsSyncWithServerTask(offline, offlineSave, FakeUserLookup()).invoke()
        verifySuspend(VerifyMode.exactly(1)) { offlineSave.invoke(stored, listOf(joined)) }
    }

    @Test
    fun `the users messages name are looked up before they are saved`() = runTest {
        val poll = PollMessage("Lunch?", listOf(PollOption("a", "Pizza", listOf(UserId("voter")))), multipleAnswers = false)
        val m1 = message("conv_1", "m1", 6L, sender = "sender", content = poll,
            reactions = listOf(MessageReaction("❤️", UserId("fan"), Instant.fromEpochMilliseconds(1))))
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_1"))
            everySuspend { findConversation("conv_1") } returns conv1
            everySuspend { obtainLastMessageSeqNo("conv_1") } returns 5L
            everySuspend { syncConversationFromServer("conv_1", 5L) } returns Result.success(listOf(m1))
        }
        val users = FakeUserLookup(unreachable = setOf("voter"))

        ConversationsSyncWithServerTask(repo, saveTask(), users).invoke()

        assertEquals(setOf(UserId("sender"), UserId("fan"), UserId("voter")), users.requested.single().toSet())
    }
}
