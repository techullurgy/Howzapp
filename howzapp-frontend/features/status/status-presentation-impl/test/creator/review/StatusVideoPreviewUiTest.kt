package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import MediaRequest
import PlayerCommand
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.core.ui.videoeditor.TrimRange
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeMediaPlayer
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class StatusVideoPreviewUiTest {

    @Test
    fun `the kept part plays from its start and loops at its end`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        var range by mutableStateOf(TrimRange(5_000, 15_000))
        var show by mutableStateOf(true)

        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                if (show) StatusVideoPreview(identifier = "/cache/VID.mp4", range = range, suspended = false)
            }
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()

        val player = players.single()
        val load = player.dispatched.filterIsInstance<PlayerCommand.Load>().single()
        assertEquals(MediaRequest.Local("/cache/VID.mp4"), load.request)
        assertTrue(PlayerCommand.SeekTo(5_000) in player.dispatched)
        assertTrue(PlayerCommand.Play in player.dispatched)

        // Reaching the end of the kept part jumps back to its start.
        player.dispatched.clear()
        player.playbackState.value = player.playbackState.value.copy(currentPositionMs = 15_100)
        waitForIdle()
        assertEquals(PlayerCommand.SeekTo(5_000), player.dispatched.first())

        // Moving the range restarts from the new start once it settles.
        player.playbackState.value = player.playbackState.value.copy(currentPositionMs = 6_000)
        player.dispatched.clear()
        range = TrimRange(20_000, 30_000)
        mainClock.advanceTimeBy(500)
        waitForIdle()
        assertTrue(PlayerCommand.SeekTo(20_000) in player.dispatched)

        show = false
        waitForIdle()
        assertEquals(PlayerCommand.Release, player.dispatched.last())
    }

    @Test
    fun `it pauses while suspended and on tap`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        var suspended by mutableStateOf(false)

        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                StatusVideoPreview(identifier = "/cache/VID.mp4", range = TrimRange(0, 10_000), suspended = suspended)
            }
        }
        waitForIdle()
        val player = players.single()
        assertEquals(PlayerCommand.Play, player.dispatched.last { it == PlayerCommand.Play || it == PlayerCommand.Pause })

        suspended = true
        waitForIdle()
        assertEquals(PlayerCommand.Pause, player.dispatched.last())

        suspended = false
        waitForIdle()
        onNodeWithTag("creator_video_player").performClick()
        waitForIdle()
        assertEquals(PlayerCommand.Pause, player.dispatched.last { it == PlayerCommand.Play || it == PlayerCommand.Pause })
    }

    @Test
    fun `the speaker button mutes and unmutes the preview`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                StatusVideoPreview(identifier = "/cache/VID.mp4", range = TrimRange(0, 10_000), suspended = false)
            }
        }
        waitForIdle()
        val player = players.single()
        assertEquals(PlayerCommand.SetMuted(false), player.dispatched.filterIsInstance<PlayerCommand.SetMuted>().last())

        onNodeWithContentDescription("Mute").performClick()
        waitForIdle()
        assertEquals(PlayerCommand.SetMuted(true), player.dispatched.filterIsInstance<PlayerCommand.SetMuted>().last())
        // Muting does not pause it.
        assertEquals(PlayerCommand.Play, player.dispatched.last { it == PlayerCommand.Play || it == PlayerCommand.Pause })

        onNodeWithContentDescription("Unmute").performClick()
        waitForIdle()
        assertEquals(PlayerCommand.SetMuted(false), player.dispatched.filterIsInstance<PlayerCommand.SetMuted>().last())
    }

    @Test
    fun `without a player nothing is drawn so the cover frame shows`() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { error("no player") }) {
                StatusVideoPreview(identifier = "/cache/VID.mp4", range = TrimRange(0, 10_000), suspended = false)
            }
        }
        onNodeWithTag("creator_video_player").assertDoesNotExist()
    }
}
