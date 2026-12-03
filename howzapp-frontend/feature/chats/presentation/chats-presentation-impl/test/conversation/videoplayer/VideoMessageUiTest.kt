package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import PlaybackState
import PlaybackStatus
import PlayerError
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.FakeMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.MediaDownloadBinding
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.WithMediaDownloads
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content.VideoMessageUiItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class VideoMessageUiTest {

    private val downloads = FakeMediaDownloads()
    private val media = Media(MediaId("m1"), "https://cdn/v.mp4", null, "video/mp4", 5_242_880, 10, 10)
    private val video = VideoMessage(media, "A caption", 74)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- the video in the chat -----------------------------------------------------------------

    private fun androidx.compose.ui.test.ComposeUiTest.showBubble(
        status: MediaDownloadStatus,
        opened: MutableList<String> = mutableListOf(),
        onOpen: (() -> Unit)? = { opened += "open" },
    ) {
        downloads.set("m1", status)
        setContent {
            AppTheme {
                WithMediaDownloads(downloads) {
                    VideoMessageUiItem(video, ChatPreview.other(), conversationId = "c1", onOpen = onOpen)
                }
            }
        }
    }

    @Test
    fun `tapping the video opens the player in every download state`() = runComposeUiTest {
        listOf(
            MediaDownloadStatus.NotDownloaded,
            MediaDownloadStatus.Queued,
            MediaDownloadStatus.Downloading(0.04f),
            MediaDownloadStatus.Failed("x"),
            MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"),
            MediaDownloadStatus.Unsupported,
        ).forEach { status ->
            val opened = mutableListOf<String>()
            showBubble(status, opened)

            onNodeWithTag("video_message_open").performClick()

            assertEquals(listOf("open"), opened, "state $status")
        }
    }

    @Test
    fun `the play icon and duration are shown before the video is downloaded`() = runComposeUiTest {
        showBubble(MediaDownloadStatus.NotDownloaded)

        onNodeWithContentDescription("Play video").assertIsDisplayed()
        onNodeWithText("1:14").assertIsDisplayed()
        onNodeWithText("A caption").assertIsDisplayed()
    }

    @Test
    fun `the download chip starts the download and does not open the player`() = runComposeUiTest {
        val opened = mutableListOf<String>()
        showBubble(MediaDownloadStatus.NotDownloaded, opened)

        onNodeWithContentDescription("Download").performClick()

        assertEquals(listOf("m1"), downloads.downloads)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `the chip cancels a running download without opening the player`() = runComposeUiTest {
        val opened = mutableListOf<String>()
        showBubble(MediaDownloadStatus.Downloading(0.04f), opened)

        onNodeWithContentDescription("Cancel download").performClick()

        assertEquals(listOf("m1"), downloads.cancels)
        assertEquals(emptyList(), opened)
    }

    @Test
    fun `a downloaded video shows no download chip`() = runComposeUiTest {
        showBubble(MediaDownloadStatus.Downloaded("/media/c1/m1.mp4"))

        onNodeWithContentDescription("Download").assertDoesNotExist()
        onNodeWithContentDescription("Cancel download").assertDoesNotExist()
    }

    @Test
    fun `a video without an open action is not clickable`() = runComposeUiTest {
        showBubble(MediaDownloadStatus.NotDownloaded, onOpen = null)

        onNodeWithTag("video_message_open").assertDoesNotExist()
    }

    // --- the player screen ---------------------------------------------------------------------

    private val ready = VideoPlayerUiState.Ready(media, "A caption", 74, playsFromDevice = false, playbackSupported = true)
    private val playing = PlaybackState(status = PlaybackStatus.READY, isPlaying = true, currentPositionMs = 20_000, durationMs = 74_000)

    private class PlayerCalls {
        val actions = mutableListOf<String>()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.showPlayer(
        state: VideoPlayerUiState,
        playback: PlaybackState = PlaybackState(),
        download: MediaDownloadBinding = MediaDownloadBinding(MediaDownloadStatus.NotDownloaded) {},
        calls: PlayerCalls = PlayerCalls(),
    ) = setContent {
        AppTheme {
            VideoMessagePlayerContent(
                state = state, playback = playback, download = download,
                onTogglePlay = { calls.actions += "toggle" }, onSeek = { calls.actions += "seek $it" },
                onToggleMute = { calls.actions += "mute" }, onRetry = { calls.actions += "retry" },
                onClose = { calls.actions += "close" }
            )
        }
    }

    @Test
    fun `the player shows the playing state with times and the pause action`() = runComposeUiTest {
        val calls = PlayerCalls()
        showPlayer(ready, playing, calls = calls)

        onNodeWithText("0:20").assertIsDisplayed()
        onNodeWithText("1:14").assertIsDisplayed()
        onNodeWithContentDescription("Pause").performClick()
        onNodeWithText("Mute").performClick()
        onNodeWithContentDescription("Close").performClick()

        assertEquals(listOf("toggle", "mute", "close"), calls.actions)
    }

    @Test
    fun `a paused player offers play and a muted one offers unmute`() = runComposeUiTest {
        showPlayer(ready, playing.copy(isPlaying = false, isMuted = true))

        onNodeWithContentDescription("Play").assertIsDisplayed()
        onNodeWithText("Unmute").assertIsDisplayed()
    }

    @Test
    fun `the player shows the download progress of the bubble and cancels it`() = runComposeUiTest {
        val cancelled = mutableListOf<String>()
        showPlayer(ready, playing, MediaDownloadBinding(MediaDownloadStatus.Downloading(0.04f)) { cancelled += "cancel" })

        onNodeWithText("Downloading 4%").assertIsDisplayed()
        onNodeWithContentDescription("Cancel download").performClick()

        assertEquals(listOf("cancel"), cancelled)
    }

    @Test
    fun `the player says where the video plays from`() = runComposeUiTest {
        showPlayer(ready.copy(playsFromDevice = true), playing, MediaDownloadBinding(MediaDownloadStatus.Downloaded("/p")) {})

        onNodeWithText("Saved on this device").assertIsDisplayed()
    }

    @Test
    fun `an error offers retry`() = runComposeUiTest {
        val calls = PlayerCalls()
        showPlayer(ready, PlaybackState(error = PlayerError.Network("Network error")), calls = calls)

        onNodeWithText("Network error").assertIsDisplayed()
        onNodeWithTag("video_retry").performClick()

        assertEquals(listOf("retry"), calls.actions)
    }

    @Test
    fun `a message that is gone shows a note and can be closed`() = runComposeUiTest {
        val calls = PlayerCalls()
        showPlayer(VideoPlayerUiState.NotFound, calls = calls)

        onNodeWithText("This video is no longer available").assertIsDisplayed()
        onNodeWithContentDescription("Close").performClick()

        assertEquals(listOf("close"), calls.actions)
    }

    @Test
    fun `where video cannot be played the screen says so and still offers the download`() = runComposeUiTest {
        showPlayer(ready.copy(playbackSupported = false))

        onNodeWithText("Video playback is not supported here").assertIsDisplayed()
        onNodeWithContentDescription("Download").assertIsDisplayed()
    }
}
