package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Instant

class ConversationsSyncWithServerTaskTest {

    private val conv1 = Conversation.Direct("conv_1", "peer_1")
    private val conv2 = Conversation.Direct("conv_2", "peer_2")

    private fun message(convId: String, msgId: String, seqNo: Long) = ConversationMessage(
        id = ConversationMessageId(msgId),
        conversationId = ConversationId(convId),
        seqNo = seqNo,
        senderId = UserId("u1"),
        content = TextMessage("Msg $msgId"),
        timestamp = Instant.fromEpochMilliseconds(seqNo * 1000L),
        status = MessageDeliveryStatus.DELIVERED
    )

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
        val saveTask = mock<SaveMessagesToLocalDatabaseTask> {
            everySuspend { invoke(any(), any()) } returns Unit
        }

        ConversationsSyncWithServerTask(repo, saveTask).invoke()

        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv1, listOf(m1)) }
        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv2, listOf(m2)) }
    }

    @Test
    fun `when syncHandshake fails then does not sync any conversation`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.failure(RuntimeException("Handshake failed"))
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        ConversationsSyncWithServerTask(repo, saveTask).invoke()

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
        val saveTask = mock<SaveMessagesToLocalDatabaseTask> {
            everySuspend { invoke(any(), any()) } returns Unit
        }

        ConversationsSyncWithServerTask(repo, saveTask).invoke()

        verifySuspend(VerifyMode.exactly(1)) { saveTask.invoke(conv2, listOf(m2)) }
    }

    @Test
    fun `when a conversation is not known locally then it is skipped without fetching`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { syncHandshake() } returns Result.success(listOf("conv_unknown"))
            everySuspend { findConversation("conv_unknown") } returns null
        }
        val saveTask = mock<SaveMessagesToLocalDatabaseTask>()

        ConversationsSyncWithServerTask(repo, saveTask).invoke()

        verifySuspend(VerifyMode.not) { repo.syncConversationFromServer(any(), any()) }
        verifySuspend(VerifyMode.not) { saveTask.invoke(any(), any()) }
    }
}
