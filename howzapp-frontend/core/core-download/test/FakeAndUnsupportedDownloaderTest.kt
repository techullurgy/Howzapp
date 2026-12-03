package com.techullurgy.howzapp.core.download

import com.techullurgy.howzapp.core.download.testing.FakeFileDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FakeAndUnsupportedDownloaderTest {
    private val request = DownloadRequest("m1", "https://x/y.jpg", "c1/m1.jpg")

    @Test
    fun unsupportedDownloaderFailsEveryRequest() = runTest {
        val downloader = UnsupportedFileDownloader()
        assertFalse(downloader.isSupported)

        val seen = mutableListOf<DownloadUpdate>()
        val job = launch(Dispatchers.Unconfined) { downloader.updates.collect { seen += it } }

        downloader.enqueue(request)

        val update = seen.single()
        job.cancel()
        assertEquals("m1", update.id)
        assertEquals(DownloadState.Failed(DownloadFailureReason.Unsupported), update.state)
        assertTrue(downloader.reconcile().isEmpty())
    }

    @Test
    fun fakeIgnoresDuplicateEnqueueAndReportsCancel() = runTest {
        val fake = FakeFileDownloader()
        val seen = mutableListOf<DownloadUpdate>()
        val job = launch(Dispatchers.Unconfined) { fake.updates.collect { seen += it } }

        fake.enqueue(request)
        fake.enqueue(request)
        fake.emit("m1", DownloadState.Running(0.5f))
        fake.cancel("m1")
        fake.cancel("m1")

        assertEquals(1, fake.requests.size)
        assertEquals(listOf("m1"), fake.cancelled)
        assertEquals(
            listOf(DownloadState.Queued, DownloadState.Running(0.5f), DownloadState.Cancelled),
            seen.map { it.state }
        )
        job.cancel()
    }

    @Test
    fun finishedStatesAreFinished() {
        assertTrue(DownloadState.Completed("a").isFinished)
        assertTrue(DownloadState.Cancelled.isFinished)
        assertTrue(DownloadState.Failed(DownloadFailureReason.Network).isFinished)
        assertFalse(DownloadState.Queued.isFinished)
        assertFalse(DownloadState.Running(null).isFinished)
    }
}
