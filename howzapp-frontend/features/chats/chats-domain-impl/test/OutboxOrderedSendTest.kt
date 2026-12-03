package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.MessageFileUploadTask
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * Per-conversation ordering: a failed entry holds back every later entry of its
 * conversation until it is deleted or retried successfully.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OutboxOrderedSendTest {

    private fun entry(
        id: String,
        timestampMs: Long,
        conversationId: String = "conv_1",
        status: MessageOutboxStatus = MessageOutboxStatus.READY,
    ) = MessageOutboxEntry(
        id = id,
        conversationId = conversationId,
        batchId = "batch_$id",
        timestamp = Instant.fromEpochMilliseconds(timestampMs),
        payload = TextMessage(id),
        status = status,
        updateTime = Instant.fromEpochMilliseconds(timestampMs)
    )

    private class Harness(
        val outbox: MutableSharedFlow<List<MessageOutboxEntry>>,
        val sendAttempts: MutableList<String>,
        val sent: MutableList<String>,
        val failed: MutableList<String>,
        val failing: MutableSet<String>,
    )

    /** sendMessage fails for any entry id in [Harness.failing]; payload text is the entry id. */
    private fun TestScope.startObserver(): Harness {
        val outbox = MutableSharedFlow<List<MessageOutboxEntry>>(replay = 1)
        val harness = Harness(outbox, mutableListOf(), mutableListOf(), mutableListOf(), mutableSetOf())

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outbox
            everySuspend { sendMessage(any(), any(), any()) } calls { scope ->
                val id = (scope.args[2] as TextMessage).text
                harness.sendAttempts.add(id)
                if (id in harness.failing) {
                    Result.failure(RuntimeException("Send failed: $id"))
                } else {
                    harness.sent.add(id)
                    Result.success(
                        ConversationMessage(
                            id = ConversationMessageId("msg_$id"),
                            conversationId = ConversationId(scope.args[0] as String),
                            seqNo = 1L,
                            senderId = UserId("me"),
                            content = TextMessage(id),
                            timestamp = Instant.fromEpochMilliseconds(1L),
                            status = MessageDeliveryStatus.SENT
                        )
                    )
                }
            }
            everySuspend { saveMessages(any()) } returns Unit
            everySuspend { markOutboxEntryAsComplete(any()) } returns Unit
            everySuspend { updateMessageOutboxStateTo(any(), MessageOutboxStatus.FAILED) } calls { scope ->
                harness.failed.add((scope.args[0] as String).removePrefix("batch_"))
            }
        }
        val chatSync = mock<ChatSyncManager> {
            every { connectionState } returns MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        }

        DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = mock<MessageFileUploadTask>(),
            chatSyncManager = chatSync
        ).observe()
        runCurrent()

        return harness
    }

    /** Lets every send retry of a failing entry run out (1s + 2s + 4s backoff). */
    private fun TestScope.exhaustRetries() {
        advanceTimeBy(8_000)
        runCurrent()
    }

    @Test
    fun `when entries arrive out of order then sends them by timestamp`() = runTest {
        val h = startObserver()

        h.outbox.emit(listOf(entry("m3", 3), entry("m1", 1), entry("m2", 2)))
        runCurrent()

        assertEquals(listOf("m1", "m2", "m3"), h.sent)
    }

    @Test
    fun `when an entry fails then later entries of that conversation stay pending`() = runTest {
        val h = startObserver()
        h.failing += "m2"

        val snapshot = listOf(entry("m1", 1), entry("m2", 2), entry("m3", 3))
        h.outbox.emit(snapshot)
        exhaustRetries()

        assertEquals(listOf("m1"), h.sent)
        assertEquals(listOf("m2"), h.failed)

        // Stale snapshot (outbox has not reflected FAILED yet) must neither retry m2 nor send m3.
        h.outbox.emit(snapshot.drop(1))
        exhaustRetries()

        // Outbox now shows m2 as FAILED.
        h.outbox.emit(listOf(entry("m2", 2, status = MessageOutboxStatus.FAILED), entry("m3", 3)))
        exhaustRetries()

        assertEquals(listOf("m1"), h.sent)
        assertEquals(4, h.sendAttempts.count { it == "m2" })
        assertEquals(0, h.sendAttempts.count { it == "m3" })
    }

    @Test
    fun `when the failed entry is deleted then the next entry is sent`() = runTest {
        val h = startObserver()
        h.failing += "m1"

        h.outbox.emit(listOf(entry("m1", 1), entry("m2", 2)))
        exhaustRetries()
        h.outbox.emit(listOf(entry("m1", 1, status = MessageOutboxStatus.FAILED), entry("m2", 2)))
        runCurrent()
        assertEquals(emptyList(), h.sent)

        h.outbox.emit(listOf(entry("m2", 2)))
        runCurrent()

        assertEquals(listOf("m2"), h.sent)
    }

    @Test
    fun `when the failed entry is retried and succeeds then it is sent before the next one`() = runTest {
        val h = startObserver()
        h.failing += "m1"

        h.outbox.emit(listOf(entry("m1", 1), entry("m2", 2)))
        exhaustRetries()
        h.outbox.emit(listOf(entry("m1", 1, status = MessageOutboxStatus.FAILED), entry("m2", 2)))
        runCurrent()

        // User taps retry: entry goes back to READY and the network now works.
        h.failing.clear()
        h.outbox.emit(listOf(entry("m1", 1, status = MessageOutboxStatus.READY), entry("m2", 2)))
        runCurrent()

        assertEquals(listOf("m1", "m2"), h.sent)
    }

    @Test
    fun `when a cancelled entry heads the conversation then later entries stay pending`() = runTest {
        val h = startObserver()

        h.outbox.emit(listOf(entry("m1", 1, status = MessageOutboxStatus.CANCELLED), entry("m2", 2)))
        runCurrent()

        assertEquals(emptyList(), h.sendAttempts)
    }

    @Test
    fun `when one conversation is blocked then other conversations keep sending`() = runTest {
        val h = startObserver()
        h.failing += "a1"

        h.outbox.emit(
            listOf(
                entry("a1", 1, conversationId = "conv_a"),
                entry("a2", 2, conversationId = "conv_a"),
                entry("b1", 1, conversationId = "conv_b"),
                entry("b2", 2, conversationId = "conv_b"),
            )
        )
        exhaustRetries()

        assertEquals(listOf("b1", "b2"), h.sent)
        assertEquals(0, h.sendAttempts.count { it == "a2" })
    }

    @Test
    fun `when an older entry is still sending then a newer one waits for it`() = runTest {
        val outbox = MutableSharedFlow<List<MessageOutboxEntry>>(replay = 1)
        val gate = CompletableDeferred<Unit>()
        val sendStarted = mutableListOf<String>()

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outbox
            everySuspend { sendMessage(any(), any(), any()) } calls { scope ->
                val id = (scope.args[2] as TextMessage).text
                sendStarted.add(id)
                if (id == "m1") gate.await()
                Result.success(
                    ConversationMessage(
                        id = ConversationMessageId("msg_$id"),
                        conversationId = ConversationId("conv_1"),
                        seqNo = 1L,
                        senderId = UserId("me"),
                        content = TextMessage(id),
                        timestamp = Instant.fromEpochMilliseconds(1L),
                        status = MessageDeliveryStatus.SENT
                    )
                )
            }
            everySuspend { saveMessages(any()) } returns Unit
            everySuspend { markOutboxEntryAsComplete(any()) } returns Unit
        }
        val chatSync = mock<ChatSyncManager> {
            every { connectionState } returns MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        }
        DefaultMessageOutboxUpstreamObserver(repo, backgroundScope, mock<MessageFileUploadTask>(), chatSync).observe()
        runCurrent()

        outbox.emit(listOf(entry("m1", 1)))
        runCurrent()
        outbox.emit(listOf(entry("m1", 1), entry("m2", 2)))
        runCurrent()

        assertEquals(listOf("m1"), sendStarted)

        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf("m1", "m2"), sendStarted)
    }
}
