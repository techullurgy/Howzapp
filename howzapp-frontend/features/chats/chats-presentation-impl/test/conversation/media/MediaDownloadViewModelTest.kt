package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class MediaDownloadViewModelTest {
    private val downloads = FakeMediaDownloads()
    private val media = Media(MediaId("m1"), "https://cdn/m1", null, "image/jpeg", 100, null, null)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MediaDownloadViewModel(downloads.observe, downloads.download, downloads.cancel, "c1", media)

    @Test
    fun statusFollowsTheDownloadState() = runTest {
        val viewModel = viewModel()
        val job = viewModel.status.launchIn(backgroundScope)
        runCurrent()

        downloads.set("m1", MediaDownloadStatus.Downloading(0.3f))
        runCurrent()
        assertEquals(MediaDownloadStatus.Downloading(0.3f), viewModel.status.value)

        downloads.set("m1", MediaDownloadStatus.Downloaded("/media/c1/m1.jpg"))
        runCurrent()
        assertEquals(MediaDownloadStatus.Downloaded("/media/c1/m1.jpg"), viewModel.status.value)
        job.cancel()
    }

    @Test
    fun actionStartsCancelsOrDoesNothingByState() = runTest {
        val viewModel = viewModel()
        viewModel.status.launchIn(backgroundScope)
        runCurrent()

        downloads.set("m1", MediaDownloadStatus.NotDownloaded)
        runCurrent()
        viewModel.onAction()
        downloads.set("m1", MediaDownloadStatus.Failed("x"))
        runCurrent()
        viewModel.onAction()
        downloads.set("m1", MediaDownloadStatus.Downloading(0.1f))
        runCurrent()
        viewModel.onAction()
        downloads.set("m1", MediaDownloadStatus.Queued)
        runCurrent()
        viewModel.onAction()
        downloads.set("m1", MediaDownloadStatus.Downloaded("/p"))
        runCurrent()
        viewModel.onAction()
        downloads.set("m1", MediaDownloadStatus.Unsupported)
        runCurrent()
        viewModel.onAction()

        assertEquals(listOf("m1", "m1"), downloads.downloads)
        assertEquals(listOf("m1", "m1"), downloads.cancels)
    }
}
