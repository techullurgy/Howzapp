package com.techullurgy.howzapp.feature.chats.data.tasks

import com.techullurgy.howzapp.core.network.fileupload.FileUploadClient
import com.techullurgy.howzapp.core.network.fileupload.UploadFileRequest
import com.techullurgy.howzapp.core.network.fileupload.UploadFileState
import com.techullurgy.howzapp.core.network.fileupload.UploadFileUpdate
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class DefaultMessageFileUploadTaskTest {

    @Test
    fun `when batch has multiple images then uploads all and forwards each upload state to repository`() = runTest {
        val uploads = listOf(
            MessageUpload(batchId = "batch_1", uploadId = "up_1", identifier = "/tmp/img_1.jpg"),
            MessageUpload(batchId = "batch_1", uploadId = "up_2", identifier = "/tmp/img_2.jpg"),
            MessageUpload(batchId = "batch_1", uploadId = "up_3", identifier = "/tmp/img_3.jpg")
        )

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = ImageMessage(
                medias = (1..3).map { i ->
                    Media(
                        id = MediaId("up_$i"),
                        url = "/tmp/img_$i.jpg",
                        thumbnailUrl = null,
                        mimeType = "image/jpeg",
                        sizeBytes = 100L,
                        width = 100,
                        height = 100
                    )
                },
                caption = "Trip photos"
            ),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        val repo = mock<ConversationRepository> {
            everySuspend { findBatchInMessageUploadsPending("batch_1") } returns uploads
            every { isBatchCancelledInMessageOutbox("batch_1") } returns flowOf(false)
            everySuspend { updateMessageUploadState(any(), any()) } returns Unit
        }

        val capturedRequests = mutableListOf<UploadFileRequest>()
        val uploadClient = mock<FileUploadClient> {
            everySuspend { uploadFiles(any(), any(), any()) } calls { scope ->
                @Suppress("UNCHECKED_CAST")
                val requests = scope.args[0] as List<UploadFileRequest>
                @Suppress("UNCHECKED_CAST")
                val onUpdate = scope.args[2] as suspend (UploadFileUpdate) -> Unit
                capturedRequests.addAll(requests)
                requests.forEach { req ->
                    onUpdate(
                        UploadFileUpdate(
                            uploadId = req.uploadId,
                            state = UploadFileState.Completed("https://cdn.example.com/${req.uploadId.id}.jpg")
                        )
                    )
                }
            }
        }

        val task = DefaultMessageFileUploadTask(
            conversationRepository = repo,
            fileUploadClient = uploadClient
        )

        task.invoke(entry)

        assertEquals(listOf("up_1", "up_2", "up_3"), capturedRequests.map { it.uploadId.id })
        (1..3).forEach { i ->
            verifySuspend(VerifyMode.exactly(1)) {
                repo.updateMessageUploadState(
                    "up_$i",
                    MessageUploadStatus.Completed("https://cdn.example.com/up_$i.jpg")
                )
            }
        }
    }

    @Test
    fun `when upload client emits all lifecycle states then maps every state to repository`() = runTest {
        val uploads = listOf(
            MessageUpload(batchId = "batch_1", uploadId = "up_1", identifier = "/tmp/img_1.jpg")
        )
        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = ImageMessage(
                medias = listOf(
                    Media(
                        id = MediaId("up_1"),
                        url = "/tmp/img_1.jpg",
                        thumbnailUrl = null,
                        mimeType = "image/jpeg",
                        sizeBytes = 100L,
                        width = 100,
                        height = 100
                    )
                ),
                caption = null
            ),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        val recordedStates = mutableListOf<MessageUploadStatus>()
        val repo = mock<ConversationRepository> {
            everySuspend { findBatchInMessageUploadsPending("batch_1") } returns uploads
            every { isBatchCancelledInMessageOutbox("batch_1") } returns flowOf(false)
            everySuspend { updateMessageUploadState("up_1", any()) } calls { scope ->
                recordedStates.add(scope.args[1] as MessageUploadStatus)
                Unit
            }
        }

        val uploadClient = mock<FileUploadClient> {
            everySuspend { uploadFiles(any(), any(), any()) } calls { scope ->
                @Suppress("UNCHECKED_CAST")
                val requests = scope.args[0] as List<UploadFileRequest>
                @Suppress("UNCHECKED_CAST")
                val onUpdate = scope.args[2] as suspend (UploadFileUpdate) -> Unit
                val id = requests.single().uploadId
                onUpdate(UploadFileUpdate(id, UploadFileState.Initiated))
                onUpdate(UploadFileUpdate(id, UploadFileState.Uploading(45f)))
                onUpdate(UploadFileUpdate(id, UploadFileState.Completed("https://cdn.example.com/up_1.jpg")))
                onUpdate(UploadFileUpdate(id, UploadFileState.Failed(RuntimeException("boom"))))
                onUpdate(UploadFileUpdate(id, UploadFileState.Cancelled))
            }
        }

        DefaultMessageFileUploadTask(repo, uploadClient).invoke(entry)

        assertEquals(
            listOf(
                MessageUploadStatus.Initiated,
                MessageUploadStatus.Uploading(45f),
                MessageUploadStatus.Completed("https://cdn.example.com/up_1.jpg"),
                MessageUploadStatus.Failed,
                MessageUploadStatus.Cancelled
            ),
            recordedStates
        )
    }

    @Test
    fun `when batch is cancelled in outbox then cancellationSignal emits Unit only after true`() = runTest {
        val cancelledFlow = MutableStateFlow(false)
        val repo = mock<ConversationRepository> {
            everySuspend { findBatchInMessageUploadsPending("batch_1") } returns emptyList()
            every { isBatchCancelledInMessageOutbox("batch_1") } returns cancelledFlow
        }

        val signalEmissions = mutableListOf<Unit>()
        val uploadClient = mock<FileUploadClient> {
            everySuspend { uploadFiles(any(), any(), any()) } calls { scope ->
                @Suppress("UNCHECKED_CAST")
                val signal = scope.args[1] as Flow<Unit>
                val collectJob = launch { signal.toList(signalEmissions) }
                testScheduler.runCurrent()
                assertTrue(signalEmissions.isEmpty())
                cancelledFlow.value = true
                testScheduler.runCurrent()
                assertEquals(1, signalEmissions.size)
                collectJob.cancel()
            }
        }

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = ImageMessage(medias = emptyList(), caption = null),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        DefaultMessageFileUploadTask(repo, uploadClient).invoke(entry)
    }

    @Test
    fun `when building upload requests then sends the size as a query param and commits with POST`() = runTest {
        val uploads = listOf(
            MessageUpload(batchId = "batch_1", uploadId = "up_1", identifier = "/nonexistent/img_1.jpg")
        )
        val repo = mock<ConversationRepository> {
            everySuspend { findBatchInMessageUploadsPending("batch_1") } returns uploads
            every { isBatchCancelledInMessageOutbox("batch_1") } returns flowOf(false)
        }

        var capturedRequest: UploadFileRequest? = null
        val uploadClient = mock<FileUploadClient> {
            everySuspend { uploadFiles(any(), any(), any()) } calls { scope ->
                @Suppress("UNCHECKED_CAST")
                capturedRequest = (scope.args[0] as List<UploadFileRequest>).single()
            }
        }

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = ImageMessage(medias = emptyList(), caption = null),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        DefaultMessageFileUploadTask(repo, uploadClient).invoke(entry)

        assertEquals("up_1", capturedRequest?.uploadId?.id)
        assertEquals("/signing-url", capturedRequest?.initParams?.url)
        assertEquals(NetworkRequestMethod.GET, capturedRequest?.initParams?.method)
        assertEquals(0L, capturedRequest?.initParams?.queryParams?.get("sizeBytes"))
        assertEquals(null, capturedRequest?.initParams?.headers?.get("Content-Length"))
        assertEquals("/commit", capturedRequest?.commitParams?.url)
        assertEquals(NetworkRequestMethod.POST, capturedRequest?.commitParams?.method)
    }

    @Test
    fun `when no pending uploads exist then passes empty request list to client`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { findBatchInMessageUploadsPending("batch_1") } returns emptyList()
            every { isBatchCancelledInMessageOutbox("batch_1") } returns flowOf(false)
        }

        var capturedCount = -1
        val uploadClient = mock<FileUploadClient> {
            everySuspend { uploadFiles(any(), any(), any()) } calls { scope ->
                @Suppress("UNCHECKED_CAST")
                capturedCount = (scope.args[0] as List<UploadFileRequest>).size
            }
        }

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = ImageMessage(medias = emptyList(), caption = null),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        DefaultMessageFileUploadTask(repo, uploadClient).invoke(entry)

        assertEquals(0, capturedCount)
    }
}
