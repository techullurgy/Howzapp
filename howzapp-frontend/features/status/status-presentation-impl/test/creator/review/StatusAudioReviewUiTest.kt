package com.techullurgy.howzapp.feature.status.presentation.impl.creator.review

import MediaRequest
import PlaybackStatus
import PlayerCommand
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeMediaPlayer
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class StatusAudioReviewUiTest {

    @Test
    fun `the recording plays and pauses from the play button and its player is released when leaving`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        var show by mutableStateOf(true)
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                if (show) StatusAudioReview("/cache/rec.m4a", durationMs = 18_000, isPosting = false, onPost = {}, onRecordAgain = {})
            }
        }
        waitForIdle()
        val player = players.single()
        val load = player.dispatched.filterIsInstance<PlayerCommand.Load>().single()
        assertEquals(MediaRequest.Local("/cache/rec.m4a", isAudioOnly = true), load.request)
        assertTrue(PlayerCommand.Play !in player.dispatched) // waits for the user

        onNodeWithContentDescription("Play").performClick()
        waitForIdle()
        assertEquals(PlayerCommand.Play, player.dispatched.last())

        player.playbackState.value = player.playbackState.value.copy(currentPositionMs = 4_200)
        waitForIdle()
        onNodeWithTag("creator_audio_duration").assertTextEquals("0:04 / 0:18")

        onNodeWithContentDescription("Pause").performClick()
        waitForIdle()
        assertEquals(PlayerCommand.Pause, player.dispatched.last())

        show = false
        waitForIdle()
        assertEquals(PlayerCommand.Release, player.dispatched.last())
    }

    @Test
    fun `after playing to the end it rewinds and plays again from the start`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                StatusAudioReview("/cache/rec.m4a", durationMs = 18_000, isPosting = false, onPost = {}, onRecordAgain = {})
            }
        }
        waitForIdle()
        val player = players.single()
        player.playbackState.value = player.playbackState.value.copy(status = PlaybackStatus.ENDED, isPlaying = false)
        waitForIdle()
        assertTrue(PlayerCommand.SeekTo(0) in player.dispatched)

        player.dispatched.clear()
        onNodeWithContentDescription("Play").performClick()
        waitForIdle()
        assertEquals(listOf(PlayerCommand.SeekTo(0), PlayerCommand.Play), player.dispatched)
    }

    @Test
    fun `while posting playback pauses and the button is disabled`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        var posting by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                StatusAudioReview("/cache/rec.m4a", durationMs = 18_000, isPosting = posting, onPost = {}, onRecordAgain = {})
            }
        }
        waitForIdle()
        onNodeWithContentDescription("Play").performClick()
        posting = true
        waitForIdle()
        assertEquals(PlayerCommand.Pause, players.single().dispatched.last())
        onNodeWithTag("creator_audio_play").assertIsNotEnabled()
    }

    @Test
    fun `without a player only the length shows`() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { error("no player") }) {
                StatusAudioReview("/cache/rec.m4a", durationMs = 18_000, isPosting = false, onPost = {}, onRecordAgain = {})
            }
        }
        onNodeWithTag("creator_audio_duration").assertTextEquals("Voice status · 0:18")
        onNodeWithTag("creator_audio_play").assertIsNotEnabled()
    }
}
