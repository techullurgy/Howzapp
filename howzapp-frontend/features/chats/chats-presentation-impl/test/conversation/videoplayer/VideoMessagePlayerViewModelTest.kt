package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import MediaPlayerWrapper
import MediaRequest
import PlayerCommand
import PlayerError
import PlaybackStatus
import androidx.compose.runtime.snapshots.Snapshot
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObtainVideoMessageUseCase
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class VideoMessagePlayerViewModelTest {

    private val downloads = FakeMediaDownloads()
    private val player = FakeMediaPlayer()
    private val media = Media(MediaId("m1"), "https://cdn/v.mp4", null, "video/mp4", 5_000_000, 10, 10)
    private val video = VideoMessage(media, "Caption", 74)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        stored: VideoMessage? = video,
        factory: () -> MediaPlayerWrapper = { player },
    ) = VideoMessagePlayerViewModel(
        obtainVideoMessageUseCase = object : ObtainVideoMessageUseCase {
            override suspend fun invoke(conversationId: String, messageId: String) = stored
        },
        observeMediaDownloadUseCase = downloads.observe,
        conversationId = "c1",
        messageId = "msg1",
        playerFactory = factory
    )

    private fun loads() = player.dispatched.filterIsInstance<PlayerCommand.Load>()

    @Test
    fun `when the video is not downloaded then it streams from the url and starts playing`() = runTest {
        downloads.set("m1", MediaDownloadStatus.NotDownloaded)

        val vm = viewModel()

        val ready = assertIs<VideoPlayerUiState.Ready>(vm.state.value)
        assertFalse(ready.playsFromDevice)
        assertTrue(ready.playbackSupported)
        assertEquals("Caption", ready.caption)
        assertEquals(PlayerCommand.Load("m1", MediaRequest.Video("https://cdn/v.mp4"), autoPlay = true), loads().single())
    }

    @Test
    fun `when the video is downloaded then it plays from the file`() = runTest {
        downloads.set("m1", MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"))

        val vm = viewModel()

        assertTrue(assertIs<VideoPlayerUiState.Ready>(vm.state.value).playsFromDevice)
        assertEquals(MediaRequest.Local("/media/c1/m1.mp4"), loads().single().request)
    }

    @Test
    fun `when the video is downloading then it streams`() = runTest {
        downloads.set("m1", MediaDownloadStatus.Downloading(0.04f))

        viewModel()

        assertEquals(MediaRequest.Video("https://cdn/v.mp4"), loads().single().request)
    }

    @Test
    fun `when the download finishes or is cancelled while watching then the playback is not restarted`() = runTest {
        downloads.set("m1", MediaDownloadStatus.Downloading(0.04f))
        val vm = viewModel()
        runCurrent()

        downloads.set("m1", MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"))
        runCurrent()
        downloads.set("m1", MediaDownloadStatus.NotDownloaded)
        runCurrent()

        assertEquals(1, loads().size)
        assertFalse(assertIs<VideoPlayerUiState.Ready>(vm.state.value).playsFromDevice)
    }

    @Test
    fun `when the message does not exist then the state is not found and no player is created`() = runTest {
        var created = false
        val vm = viewModel(stored = null, factory = { created = true; player })

        assertEquals(VideoPlayerUiState.NotFound, vm.state.value)
        assertFalse(created)
        assertNull(vm.player)
    }

    @Test
    fun `when video playback is not supported then the screen says so`() = runTest {
        val vm = viewModel(factory = { throw NotImplementedError() })

        assertFalse(assertIs<VideoPlayerUiState.Ready>(vm.state.value).playbackSupported)
        assertNull(vm.player)
        vm.togglePlay() // does nothing, does not crash
    }

    @Test
    fun `when the downloaded file cannot be played then it falls back to the url once`() = runTest {
        downloads.set("m1", MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"))
        val vm = viewModel()
        runCurrent()

        player.playbackState.value = player.playbackState.value.copy(error = PlayerError.UnsupportedOrCorrupt("bad file"))
        Snapshot.sendApplyNotifications()
        runCurrent()

        assertEquals(
            listOf<Any>(MediaRequest.Local("/media/c1/m1.mp4"), MediaRequest.Video("https://cdn/v.mp4")),
            loads().map { it.request }
        )
        assertFalse(assertIs<VideoPlayerUiState.Ready>(vm.state.value).playsFromDevice)

        // A second failure (now from the url) is not retried in a loop.
        player.playbackState.value = player.playbackState.value.copy(error = PlayerError.Network("offline"))
        Snapshot.sendApplyNotifications()
        runCurrent()
        assertEquals(2, loads().size)
    }

    @Test
    fun `when streaming fails then retry loads the same source again`() = runTest {
        downloads.set("m1", MediaDownloadStatus.NotDownloaded)
        val vm = viewModel()
        runCurrent()

        vm.retry()

        assertEquals(2, loads().size)
        assertEquals(loads()[0], loads()[1])
    }

    @Test
    fun `play pause seek and mute go to the player`() = runTest {
        val vm = viewModel()
        runCurrent()
        player.dispatched.clear()

        vm.togglePlay() // playing after autoPlay load -> pause
        vm.togglePlay() // paused -> play
        vm.seekTo(30_000)
        vm.seekTo(-5)
        vm.toggleMute()

        assertEquals(
            listOf(
                PlayerCommand.Pause, PlayerCommand.Play,
                PlayerCommand.SeekTo(30_000), PlayerCommand.SeekTo(0),
                PlayerCommand.SetMuted(true)
            ),
            player.dispatched
        )
    }

    @Test
    fun `when the video ended then play starts it from the beginning`() = runTest {
        val vm = viewModel()
        runCurrent()
        player.playbackState.value = player.playbackState.value.copy(status = PlaybackStatus.ENDED, isPlaying = false)
        player.dispatched.clear()

        vm.togglePlay()

        assertEquals(listOf(PlayerCommand.SeekTo(0), PlayerCommand.Play), player.dispatched)
    }

    @Test
    fun `when the screen is left then the player is released`() = runTest {
        val vm = viewModel()
        runCurrent()
        assertNotNull(vm.player)

        vm.release()

        assertEquals(PlayerCommand.Release, player.dispatched.last())
        assertNull(vm.player)
    }
}
