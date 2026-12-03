package com.techullurgy.howzapp.feature.chats.domain.impl.media

import com.techullurgy.howzapp.core.download.DownloadFailureReason
import com.techullurgy.howzapp.core.download.DownloadState
import com.techullurgy.howzapp.core.download.DownloadUpdate
import com.techullurgy.howzapp.core.download.testing.FakeFileDownloader
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationId
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessageId
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadRecord
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.domain.impl.observers.DefaultMediaDownloadObserver
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.DefaultAutoDownloadIncomingMediaTask
import com.techullurgy.howzapp.feature.chats.domain.impl.usecases.DefaultCancelMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.impl.usecases.DefaultDownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.impl.usecases.DefaultObserveMediaDownloadUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.models.UserExistType
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class MediaDownloadFlowTest {
    private val repo = InMemoryMediaDownloadRepository()
    private val downloader = FakeFileDownloader()
    private val storage = FakeMediaStorage()
    private val download = DefaultDownloadMediaUseCase(repo, downloader, storage)

    private val owner = User(UserId("me"), null, UserExistType.OWNER, "+1", "Me", UserOnlineStatus.None)
    private val ownerUseCase = object : ObtainOwnerUserUseCase {
        override suspend fun invoke(): User? = owner
    }

    private fun message(id: String, sender: String, content: com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent) = ConversationMessage(
        id = ConversationMessageId(id),
        conversationId = ConversationId("c1"),
        seqNo = 1,
        senderId = UserId(sender),
        content = content,
        timestamp = Instant.fromEpochMilliseconds(0),
        status = null
    )

    // -- DownloadMediaUseCase ------------------------------------------------------------------

    @Test
    fun downloadQueuesOnceAndEnqueuesTheRequest() = runTest {
        assertTrue(download("c1", testMedia("m1")))
        assertTrue(download("c1", testMedia("m1")))

        assertEquals(1, downloader.requests.size)
        assertEquals("m1", downloader.requests.single().id)
        assertEquals("c1/m1.jpg", downloader.requests.single().relativePath)
        assertEquals(MediaDownloadState.QUEUED, repo.all.getValue("m1").state)
    }

    @Test
    fun downloadRefusesWhenUnsupportedOrNotRemote() = runTest {
        assertFalse(DefaultDownloadMediaUseCase(repo, FakeFileDownloader(isSupported = false), storage)("c1", testMedia("m1")))
        assertFalse(download("c1", testMedia("m2", url = "content://local/file")))
        assertTrue(repo.all.isEmpty())
    }

    @Test
    fun failedDownloadCanBeRetriedAndDeletedFileIsFetchedAgain() = runTest {
        repo.save(MediaDownloadRecord("m1", "c1", MediaDownloadState.FAILED, null, "c1/m1.jpg", "x"))
        repo.save(MediaDownloadRecord("m2", "c1", MediaDownloadState.DOWNLOADED, 1f, "c1/m2.jpg")) // file is gone

        download("c1", testMedia("m1"))
        download("c1", testMedia("m2"))

        assertEquals(listOf("m1", "m2"), downloader.requests.map { it.id })
        assertEquals(MediaDownloadState.QUEUED, repo.all.getValue("m1").state)
    }

    @Test
    fun cancelStopsTheDownloaderAndForgetsTheRecord() = runTest {
        download("c1", testMedia("m1"))

        DefaultCancelMediaDownloadUseCase(repo, downloader)("m1")

        assertEquals(listOf("m1"), downloader.cancelled)
        assertTrue(repo.all.isEmpty())
    }

    // -- ObserveMediaDownloadUseCase -----------------------------------------------------------

    @Test
    fun statusFollowsTheRecordAndTheFileOnDisk() = runTest {
        val observe = DefaultObserveMediaDownloadUseCase(repo, downloader, storage)
        assertEquals(MediaDownloadStatus.NotDownloaded, observe("m1").first())

        repo.save(MediaDownloadRecord("m1", "c1", MediaDownloadState.DOWNLOADING, 0.4f, "c1/m1.jpg"))
        assertEquals(MediaDownloadStatus.Downloading(0.4f), observe("m1").first())

        repo.save(MediaDownloadRecord("m1", "c1", MediaDownloadState.DOWNLOADED, 1f, "c1/m1.jpg"))
        assertEquals(MediaDownloadStatus.NotDownloaded, observe("m1").first()) // file missing

        storage.files += "c1/m1.jpg"
        assertEquals(MediaDownloadStatus.Downloaded("/media/c1/m1.jpg"), observe("m1").first())
    }

    @Test
    fun unsupportedPlatformReportsUnsupportedInsteadOfNotDownloaded() = runTest {
        val observe = DefaultObserveMediaDownloadUseCase(repo, FakeFileDownloader(isSupported = false), storage)
        assertEquals(MediaDownloadStatus.Unsupported, observe("m1").first())
    }

    // -- Observer ------------------------------------------------------------------------------

    @Test
    fun observerRecordsProgressCompletionAndCancellation() = runTest {
        download("c1", testMedia("m1"))
        download("c1", testMedia("m2"))
        DefaultMediaDownloadObserver(backgroundScope, repo, downloader).observe()
        runCurrent()

        downloader.emit("m1", DownloadState.Running(0.5f))
        downloader.emit("m1", DownloadState.Running(0.505f)) // below the step: not written
        runCurrent()
        assertEquals(MediaDownloadState.DOWNLOADING, repo.all.getValue("m1").state)
        assertEquals(0.5f, repo.all.getValue("m1").progress)

        downloader.emit("m1", DownloadState.Completed("c1/m1.jpg"))
        downloader.emit("m2", DownloadState.Cancelled)
        runCurrent()
        assertEquals(MediaDownloadState.DOWNLOADED, repo.all.getValue("m1").state)
        assertFalse("m2" in repo.all)
    }

    @Test
    fun observerAppliesReconciledOutcomesAndFailsLostDownloads() = runTest {
        download("c1", testMedia("done"))
        download("c1", testMedia("lost"))
        downloader.reconcileResult = listOf(DownloadUpdate("done", DownloadState.Completed("c1/done.jpg")))

        DefaultMediaDownloadObserver(backgroundScope, repo, downloader).observe()
        runCurrent() // advanceUntilIdle skips background work

        assertEquals(MediaDownloadState.DOWNLOADED, repo.all.getValue("done").state)
        assertEquals(MediaDownloadState.FAILED, repo.all.getValue("lost").state)
    }

    @Test
    fun observerRecordsFailureReason() = runTest {
        download("c1", testMedia("m1"))
        DefaultMediaDownloadObserver(backgroundScope, repo, downloader).observe()
        runCurrent()

        downloader.emit("m1", DownloadState.Failed(DownloadFailureReason.Http, "HTTP 404"))
        runCurrent()

        assertEquals("HTTP 404", repo.all.getValue("m1").failureReason)
    }

    // -- Auto download -------------------------------------------------------------------------

    private fun auto(mode: MediaDownloadMode = MediaDownloadMode.AUTOMATIC, supported: Boolean = true): DefaultAutoDownloadIncomingMediaTask {
        val fake = if (supported) downloader else FakeFileDownloader(isSupported = false)
        return DefaultAutoDownloadIncomingMediaTask(
            FakeMediaDownloadSettings(mode), ownerUseCase,
            DefaultDownloadMediaUseCase(repo, fake, storage), fake
        )
    }

    private val incoming = listOf(
        message("a", "peer", ImageMessage(listOf(testMedia("i1"), testMedia("i2")), null)),
        message("b", "peer", VoiceMessage(testMedia("v1", "audio/mp4", "https://cdn/v1.m4a"), 3, emptyList())),
        message("c", "peer", TextMessage("hi")),
        message("d", "peer", GifMessage(testMedia("g1", "image/gif"))),
        message("e", "me", ImageMessage(listOf(testMedia("own")), null)),
    )

    @Test
    fun automaticModeDownloadsIncomingMediaOnly() = runTest {
        auto()(incoming)
        assertEquals(listOf("i1", "i2", "v1"), downloader.requests.map { it.id })
    }

    @Test
    fun manualModeAndUnsupportedPlatformsDownloadNothing() = runTest {
        auto(mode = MediaDownloadMode.MANUAL)(incoming)
        auto(supported = false)(incoming)
        assertTrue(downloader.requests.isEmpty())
    }
}
