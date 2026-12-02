package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageDeliveryStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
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
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultMessageOutboxUpstreamObserverTest {

    private val imagePayload = ImageMessage(
        medias = listOf(
            Media(
                id = MediaId("up_1"),
                url = "local://img.jpg",
                thumbnailUrl = null,
                mimeType = "image/jpeg",
                sizeBytes = 1024L,
                width = 100,
                height = 100
            )
        ),
        caption = null
    )

    private fun imageEntry(
        id: String = "out_1",
        status: MessageOutboxStatus = MessageOutboxStatus.PENDING,
        updateTimeMs: Long = 1000L
    ) = MessageOutboxEntry(
        id = id,
        conversationId = "conv_1",
        batchId = "batch_1",
        timestamp = Instant.fromEpochMilliseconds(1000L),
        payload = imagePayload,
        status = status,
        updateTime = Instant.fromEpochMilliseconds(updateTimeMs)
    )

    private val sentMessage = ConversationMessage(
        id = ConversationMessageId("msg_1"),
        conversationId = ConversationId("conv_1"),
        seqNo = 1L,
        senderId = UserId("me"),
        content = TextMessage("Hello"),
        timestamp = Instant.fromEpochMilliseconds(1000L),
        status = MessageDeliveryStatus.SENT
    )

    @Test
    fun `when connected and pending media outbox entry arrives then uploads files sends message and marks complete`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        val entry = imageEntry()

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
            everySuspend { findMessageUploadEntry("batch_1", "up_1") } returns MessageUpload(
                batchId = "batch_1",
                uploadId = "up_1",
                identifier = "local://img.jpg",
                status = MessageUploadStatus.Completed("https://cdn.example.com/img.jpg")
            )
            everySuspend { upsertMessageOutboxEntry(any()) } calls { scope ->
                scope.args[0] as MessageOutboxEntry
            }
            everySuspend { sendMessage("conv_1", "batch_1", any()) } returns Result.success(sentMessage)
            everySuspend { saveMessages(any()) } returns Unit
            everySuspend { markOutboxEntryAsComplete("out_1") } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        val observer = DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        )

        observer.observe()
        runCurrent()

        outboxFlow.emit(listOf(entry))
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { uploadTask.invoke(any()) }
        verifySuspend(VerifyMode.exactly(1)) { repo.sendMessage("conv_1", "batch_1", any()) }
        verifySuspend(VerifyMode.exactly(1)) { repo.markOutboxEntryAsComplete("out_1") }
    }

    @Test
    fun `when same outbox entry id is re-emitted with updated updateTime while in flight then does not process twice`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        val gate = CompletableDeferred<Unit>()

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
            everySuspend { findMessageUploadEntry("batch_1", "up_1") } returns MessageUpload(
                batchId = "batch_1",
                uploadId = "up_1",
                identifier = "local://img.jpg",
                status = MessageUploadStatus.Completed("https://cdn.example.com/img.jpg")
            )
            everySuspend { upsertMessageOutboxEntry(any()) } calls { scope ->
                scope.args[0] as MessageOutboxEntry
            }
            everySuspend { sendMessage("conv_1", "batch_1", any()) } returns Result.success(sentMessage)
            everySuspend { saveMessages(any()) } returns Unit
            everySuspend { markOutboxEntryAsComplete("out_1") } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } calls {
                gate.await()
            }
        }
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        val observer = DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        )

        observer.observe()
        runCurrent()

        outboxFlow.emit(listOf(imageEntry(updateTimeMs = 1000L)))
        runCurrent()
        outboxFlow.emit(listOf(imageEntry(updateTimeMs = 2000L)))
        runCurrent()

        gate.complete(Unit)
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { uploadTask.invoke(any()) }
        verifySuspend(VerifyMode.exactly(1)) { repo.markOutboxEntryAsComplete("out_1") }
    }

    @Test
    fun `when sendMessage throws across max retries then marks outbox entry as FAILED`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        val textEntry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = TextMessage("Hello"),
            status = MessageOutboxStatus.READY,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { sendMessage("conv_1", "batch_1", any()) } calls {
                throw RuntimeException("Send failed")
            }
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask>()
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        val observer = DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        )

        observer.observe()
        runCurrent()

        outboxFlow.emit(listOf(textEntry))
        advanceTimeBy(8_000)
        runCurrent()

        verifySuspend(VerifyMode.exactly(4)) { repo.sendMessage("conv_1", "batch_1", any()) }
        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
    }

    @Test
    fun `when media upload completes then sends payload with public urls not local urls`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        val sentPayloads = mutableListOf<MessageContent>()

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
            everySuspend { findMessageUploadEntry("batch_1", "up_1") } returns MessageUpload(
                batchId = "batch_1",
                uploadId = "up_1",
                identifier = "local://img.jpg",
                status = MessageUploadStatus.Completed("https://cdn.example.com/img.jpg")
            )
            everySuspend { upsertMessageOutboxEntry(any()) } calls { scope ->
                scope.args[0] as MessageOutboxEntry
            }
            everySuspend { sendMessage("conv_1", "batch_1", any()) } calls { scope ->
                sentPayloads.add(scope.args[2] as MessageContent)
                Result.success(sentMessage)
            }
            everySuspend { saveMessages(any()) } returns Unit
            everySuspend { markOutboxEntryAsComplete("out_1") } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        ).observe()
        runCurrent()

        outboxFlow.emit(listOf(imageEntry()))
        runCurrent()

        val sent = sentPayloads.single() as ImageMessage
        assertEquals(listOf("https://cdn.example.com/img.jpg"), sent.medias.map { it.url })
    }

    @Test
    fun `when sendMessage returns failure across max retries then marks FAILED and never completes`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)
        val textEntry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = TextMessage("Hello"),
            status = MessageOutboxStatus.READY,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { sendMessage("conv_1", "batch_1", any()) } returns
                Result.failure(RuntimeException("Send failed"))
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask>()
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        ).observe()
        runCurrent()

        outboxFlow.emit(listOf(textEntry))
        advanceTimeBy(8_000)
        runCurrent()

        verifySuspend(VerifyMode.exactly(4)) { repo.sendMessage("conv_1", "batch_1", any()) }
        verifySuspend(VerifyMode.not) { repo.markOutboxEntryAsComplete(any()) }
        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
    }

    @Test
    fun `when media upload fails then does not send message or mark complete`() = runTest {
        val outboxFlow = MutableSharedFlow<List<MessageOutboxEntry>>()
        val connectionState = MutableStateFlow<AppConnectionState>(AppConnectionState.Connected)

        val repo = mock<ConversationRepository> {
            every { findIncompletedOutboxEntries() } returns outboxFlow
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns false
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }
        val chatSync = mock<ChatSyncManager> {
            every { this@mock.connectionState } returns connectionState
        }

        DefaultMessageOutboxUpstreamObserver(
            conversationRepository = repo,
            scope = backgroundScope,
            messageFileUploadTask = uploadTask,
            chatSyncManager = chatSync
        ).observe()
        runCurrent()

        outboxFlow.emit(listOf(imageEntry()))
        advanceTimeBy(8_000)
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { uploadTask.invoke(any()) }
        verifySuspend(VerifyMode.not) { repo.sendMessage(any(), any(), any()) }
        verifySuspend(VerifyMode.not) { repo.markOutboxEntryAsComplete(any()) }
        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
    }
}
