package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.MessageFileUploadTask
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant

class PendingToReadyOutboxConverterTaskTest {

    private fun multiImageEntry() = MessageOutboxEntry(
        id = "out_1",
        conversationId = "conv_1",
        batchId = "batch_1",
        timestamp = Instant.fromEpochMilliseconds(1000L),
        payload = ImageMessage(
            medias = (1..3).map { i ->
                Media(
                    id = MediaId("up_$i"),
                    url = "local://img_$i.jpg",
                    thumbnailUrl = null,
                    mimeType = "image/jpeg",
                    sizeBytes = 100L,
                    width = 100,
                    height = 100
                )
            },
            caption = "Album"
        ),
        status = MessageOutboxStatus.PENDING,
        updateTime = Instant.fromEpochMilliseconds(1000L)
    )

    @Test
    fun `when multi image batch succeeds then replaces all media urls and marks entry READY`() = runTest {
        val upserted = mutableListOf<MessageOutboxEntry>()
        val repo = mock<ConversationRepository> {
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
            everySuspend { findMessageUploadEntry("batch_1", any()) } calls { scope ->
                val uploadId = scope.args[1] as String
                MessageUpload(
                    batchId = "batch_1",
                    uploadId = uploadId,
                    identifier = "local://$uploadId.jpg",
                    status = MessageUploadStatus.Completed("https://cdn.example.com/$uploadId.jpg")
                )
            }
            everySuspend { upsertMessageOutboxEntry(any()) } calls { scope ->
                val e = scope.args[0] as MessageOutboxEntry
                upserted.add(e)
                e
            }
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }

        val task = PendingToReadyOutboxConverterTask(
            conversationRepository = repo,
            messageFileUploadTask = uploadTask
        )

        val returned = task.invoke(multiImageEntry())

        val finalEntry = upserted.last()
        assertEquals(finalEntry, returned)
        assertEquals(MessageOutboxStatus.READY, finalEntry.status)
        val urls = (finalEntry.payload as ImageMessage).medias.map { it.url }
        assertEquals(
            listOf(
                "https://cdn.example.com/up_1.jpg",
                "https://cdn.example.com/up_2.jpg",
                "https://cdn.example.com/up_3.jpg"
            ),
            urls
        )
    }

    @Test
    fun `when batch upload fails then marks outbox entry as FAILED without converting urls and throws`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns false
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }

        val task = PendingToReadyOutboxConverterTask(
            conversationRepository = repo,
            messageFileUploadTask = uploadTask
        )

        assertFailsWith<OutboxUploadFailedException> {
            task.invoke(multiImageEntry())
        }

        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
        verifySuspend(VerifyMode.not) { repo.upsertMessageOutboxEntry(any()) }
    }

    @Test
    fun `when non uploadable text message then marks entry READY immediately without uploading`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.READY) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask>()

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = TextMessage("Hello"),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        val returned = PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(entry)

        assertEquals(entry.copy(status = MessageOutboxStatus.READY), returned)
        verifySuspend(VerifyMode.not) { uploadTask.invoke(any()) }
        verifySuspend(VerifyMode.not) { repo.isBatchUploadCompleteSuccessfully(any()) }
        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.READY)
        }
    }

    @Test
    fun `when system message then throws IllegalArgumentException`() = runTest {
        val repo = mock<ConversationRepository>()
        val uploadTask = mock<MessageFileUploadTask>()

        val entry = MessageOutboxEntry(
            id = "out_1",
            conversationId = "conv_1",
            batchId = "batch_1",
            timestamp = Instant.fromEpochMilliseconds(1000L),
            payload = SystemMessage(SystemEvent.UserJoined(UserId("u1"))),
            status = MessageOutboxStatus.PENDING,
            updateTime = Instant.fromEpochMilliseconds(1000L)
        )

        assertFailsWith<IllegalArgumentException> {
            PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(entry)
        }
    }

    @Test
    fun `when single media message types succeed then replaces media url and marks READY`() = runTest {
        val localMedia = Media(
            id = MediaId("up_1"),
            url = "local://file.bin",
            thumbnailUrl = null,
            mimeType = "application/octet-stream",
            sizeBytes = 123L,
            width = 100,
            height = 100
        )
        val payloads: List<MessageContent> = listOf(
            AudioMessage(media = localMedia, title = "Song", artist = "Artist", durationSeconds = 12),
            DocumentMessage(media = localMedia, fileName = "doc.pdf", fileSize = 123L, mimeType = "application/pdf"),
            GifMessage(media = localMedia),
            VideoMessage(media = localMedia, caption = "Clip", durationSeconds = 5),
            VoiceMessage(media = localMedia, durationSeconds = 3, waveForm = listOf(1, 2, 3))
        )

        payloads.forEach { payload ->
            val upserted = mutableListOf<MessageOutboxEntry>()
            val repo = mock<ConversationRepository> {
                everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
                everySuspend { findMessageUploadEntry("batch_1", "up_1") } returns MessageUpload(
                    batchId = "batch_1",
                    uploadId = "up_1",
                    identifier = "local://file.bin",
                    status = MessageUploadStatus.Completed("https://cdn.example.com/up_1.bin")
                )
                everySuspend { upsertMessageOutboxEntry(any()) } calls { scope ->
                    val e = scope.args[0] as MessageOutboxEntry
                    upserted.add(e)
                    e
                }
            }
            val uploadTask = mock<MessageFileUploadTask> {
                everySuspend { invoke(any()) } returns Unit
            }

            val entry = MessageOutboxEntry(
                id = "out_1",
                conversationId = "conv_1",
                batchId = "batch_1",
                timestamp = Instant.fromEpochMilliseconds(1000L),
                payload = payload,
                status = MessageOutboxStatus.PENDING,
                updateTime = Instant.fromEpochMilliseconds(1000L)
            )

            PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(entry)

            val finalEntry = upserted.last()
            assertEquals(MessageOutboxStatus.READY, finalEntry.status)
            val convertedUrl = when (val converted = finalEntry.payload) {
                is AudioMessage -> converted.media.url
                is DocumentMessage -> converted.media.url
                is GifMessage -> converted.media.url
                is VideoMessage -> converted.media.url
                is VoiceMessage -> converted.media.url
                else -> error("Unexpected payload: $converted")
            }
            assertEquals("https://cdn.example.com/up_1.bin", convertedUrl)
        }
    }

    @Test
    fun `when upload task throws exception then marks outbox entry as FAILED and throws`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } calls {
                throw RuntimeException("Upload crashed")
            }
        }

        assertFailsWith<OutboxUploadFailedException> {
            PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(multiImageEntry())
        }

        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
    }

    @Test
    fun `when upload entry is not Completed after batch check then marks outbox entry as FAILED and throws`() = runTest {
        val repo = mock<ConversationRepository> {
            everySuspend { isBatchUploadCompleteSuccessfully("batch_1") } returns true
            everySuspend { findMessageUploadEntry("batch_1", any()) } returns MessageUpload(
                batchId = "batch_1",
                uploadId = "up_1",
                identifier = "local://img_1.jpg",
                status = MessageUploadStatus.Uploading(50f)
            )
            everySuspend { updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED) } returns Unit
        }
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } returns Unit
        }

        assertFailsWith<OutboxUploadFailedException> {
            PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(multiImageEntry())
        }

        verifySuspend(VerifyMode.exactly(1)) {
            repo.updateMessageOutboxStateTo("batch_1", MessageOutboxStatus.FAILED)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `when coroutine is cancelled during upload then rethrows CancellationException without marking FAILED`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repo = mock<ConversationRepository>()
        val uploadTask = mock<MessageFileUploadTask> {
            everySuspend { invoke(any()) } calls {
                gate.await()
            }
        }

        val job = launch {
            PendingToReadyOutboxConverterTask(repo, uploadTask).invoke(multiImageEntry())
        }
        runCurrent()
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
        verifySuspend(VerifyMode.not) { repo.updateMessageOutboxStateTo(any(), any()) }
    }
}
