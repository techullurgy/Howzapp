package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CancelMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

/**
 * The message bubble and the player screen each have their own [MediaDownloadViewModel]; both are
 * only views of one download record, so a download started or cancelled on either side shows on the other.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VideoDownloadSourceOfTruthTest {

    /** One record, like the database row: download() writes it, cancel() deletes it, everybody observes it. */
    private class Record {
        val status = MutableStateFlow<MediaDownloadStatus>(MediaDownloadStatus.NotDownloaded)
        val observe = object : ObserveMediaDownloadUseCase {
            override fun invoke(mediaId: String): Flow<MediaDownloadStatus> = status
        }
        val download = object : DownloadMediaUseCase {
            override suspend fun invoke(conversationId: String, media: Media): Boolean {
                status.value = MediaDownloadStatus.Downloading(0.04f)
                return true
            }
        }
        val cancel = object : CancelMediaDownloadUseCase {
            override suspend fun invoke(mediaId: String) { status.value = MediaDownloadStatus.NotDownloaded }
        }
    }

    private val record = Record()
    private val media = Media(MediaId("m1"), "https://cdn/v.mp4", null, "video/mp4", 5_000_000, 10, 10)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun kotlinx.coroutines.test.TestScope.viewModel() =
        MediaDownloadViewModel(record.observe, record.download, record.cancel, "c1", media).also {
            it.status.launchIn(backgroundScope)
        }

    @Test
    fun `a download started in the bubble shows its progress in the player`() = runTest {
        val bubble = viewModel()
        val player = viewModel()
        runCurrent()

        bubble.onAction()
        runCurrent()

        assertEquals(MediaDownloadStatus.Downloading(0.04f), bubble.status.value)
        assertEquals(MediaDownloadStatus.Downloading(0.04f), player.status.value)
    }

    @Test
    fun `a download cancelled in the player is cancelled in the bubble`() = runTest {
        val bubble = viewModel()
        val player = viewModel()
        bubble.onAction()
        runCurrent()

        player.onAction() // Downloading -> cancel
        runCurrent()

        assertEquals(MediaDownloadStatus.NotDownloaded, bubble.status.value)
        assertEquals(MediaDownloadStatus.NotDownloaded, player.status.value)
    }

    @Test
    fun `a download cancelled in the bubble is cancelled in the player`() = runTest {
        val bubble = viewModel()
        val player = viewModel()
        player.onAction()
        runCurrent()
        assertEquals(MediaDownloadStatus.Downloading(0.04f), bubble.status.value)

        bubble.onAction()
        runCurrent()

        assertEquals(MediaDownloadStatus.NotDownloaded, player.status.value)
    }

    @Test
    fun `progress and completion reach both sides`() = runTest {
        val bubble = viewModel()
        val player = viewModel()
        runCurrent()

        record.status.value = MediaDownloadStatus.Downloading(0.4f)
        runCurrent()
        assertEquals(MediaDownloadStatus.Downloading(0.4f), bubble.status.value)
        assertEquals(MediaDownloadStatus.Downloading(0.4f), player.status.value)

        record.status.value = MediaDownloadStatus.Downloaded("/media/c1/m1.mp4")
        runCurrent()
        assertEquals(MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"), bubble.status.value)
        assertEquals(MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"), player.status.value)
    }
}
