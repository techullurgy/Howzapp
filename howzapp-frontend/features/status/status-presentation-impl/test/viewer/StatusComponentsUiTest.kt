package com.techullurgy.howzapp.feature.status.presentation.impl.viewer

import PlayerCommand
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.techullurgy.howzapp.feature.status.presentation.impl.FakeMediaPlayer
import com.techullurgy.howzapp.feature.status.presentation.impl.user
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.LocalStatusPlayerFactory
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.StatusTextContent
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.content.StatusVideoContent
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusGestureLayer
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusProgressBars
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.item.StatusUserHeader
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers.StatusViewersButton
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.viewers.StatusViewersSheetContent

@OptIn(ExperimentalTestApi::class)
class StatusComponentsUiTest {

    // --- Progress bars ---

    @Test
    fun `when the second status is current then earlier bars are full the current shows progress and later are empty`() =
        runComposeUiTest {
            setContent {
                AppTheme {
                    StatusProgressBars(count = 3, currentIndex = 1, currentProgress = { 0.4f })
                }
            }

            onNodeWithTag("status_progress_0").assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
            onNodeWithTag("status_progress_1").assertRangeInfoEquals(ProgressBarRangeInfo(0.4f, 0f..1f))
            onNodeWithTag("status_progress_2").assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
        }

    @Test
    fun `when the progress changes then only the current bar follows it`() = runComposeUiTest {
        var progress by mutableStateOf(0f)
        setContent {
            AppTheme {
                StatusProgressBars(count = 2, currentIndex = 0, currentProgress = { progress })
            }
        }
        onNodeWithTag("status_progress_0").assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))

        progress = 0.75f
        waitForIdle()

        onNodeWithTag("status_progress_0").assertRangeInfoEquals(ProgressBarRangeInfo(0.75f, 0f..1f))
        onNodeWithTag("status_progress_1").assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
    }

    // --- Touch handling ---

    private class Touches {
        val next = mutableListOf<Unit>()
        val previous = mutableListOf<Unit>()
        val pressed = mutableListOf<Boolean>()
    }

    private fun androidx.compose.ui.test.ComposeUiTest.setGestureLayer(touches: Touches) = setContent {
        Box(Modifier.size(400.dp, 800.dp)) {
            StatusGestureLayer(
                onTapNext = { touches.next += Unit },
                onTapPrevious = { touches.previous += Unit },
                onPressedChange = { touches.pressed += it },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    @Test
    fun `when tapping the right side then it moves to the next status`() = runComposeUiTest {
        val touches = Touches()
        setGestureLayer(touches)

        onNodeWithTag("status_gesture_layer").performTouchInput { click(Offset(width * 0.9f, centerY)) }

        assertEquals(1, touches.next.size)
        assertEquals(0, touches.previous.size)
    }

    @Test
    fun `when tapping the left side then it moves to the previous status`() = runComposeUiTest {
        val touches = Touches()
        setGestureLayer(touches)

        onNodeWithTag("status_gesture_layer").performTouchInput { click(Offset(width * 0.1f, centerY)) }

        assertEquals(1, touches.previous.size)
        assertEquals(0, touches.next.size)
    }

    @Test
    fun `when tapping just inside the threshold then the nearer edge decides`() = runComposeUiTest {
        val touches = Touches()
        setGestureLayer(touches)

        onNodeWithTag("status_gesture_layer").performTouchInput {
            click(Offset(width * 0.71f, centerY)) // inside the right 30%
            click(Offset(width * 0.29f, centerY)) // inside the left 30%
        }

        assertEquals(1, touches.next.size)
        assertEquals(1, touches.previous.size)
    }

    @Test
    fun `when tapping the middle then nothing moves`() = runComposeUiTest {
        val touches = Touches()
        setGestureLayer(touches)

        onNodeWithTag("status_gesture_layer").performTouchInput { click(center) }

        assertEquals(0, touches.next.size)
        assertEquals(0, touches.previous.size)
    }

    @Test
    fun `when a finger is held then the status is pressed until it lets go`() = runComposeUiTest {
        val touches = Touches()
        setGestureLayer(touches)

        onNodeWithTag("status_gesture_layer").performTouchInput { down(center) }
        waitForIdle()
        assertEquals(listOf(true), touches.pressed)

        onNodeWithTag("status_gesture_layer").performTouchInput { up() }
        waitForIdle()
        assertEquals(listOf(true, false), touches.pressed)
        assertEquals(0, touches.next.size + touches.previous.size)
    }

    // --- Header and content ---

    @Test
    fun `when the header is shown then it has the name the time and a working close button`() = runComposeUiTest {
        var closed = 0
        setContent {
            AppTheme {
                StatusUserHeader(
                    user = StatusUserUi("me", "You", null, isOwn = true),
                    postedText = "2h ago",
                    onClose = { closed++ }
                )
            }
        }

        onNodeWithTag("status_header_name").assertTextEquals("You")
        onNodeWithTag("status_header_time").assertTextEquals("2h ago")
        onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closed)
    }

    @Test
    fun `when a text status is shown then its text is displayed`() = runComposeUiTest {
        setContent { AppTheme { StatusTextContent("Good morning", backgroundColor = 0xFF224466) } }

        onNodeWithText("Good morning").assertIsDisplayed()
    }

    // --- Viewers of an own status ---

    @Test
    fun `when the viewers button is shown then it has the count and opens the list`() = runComposeUiTest {
        var clicks = 0
        setContent { AppTheme { StatusViewersButton(count = 7, onClick = { clicks++ }) } }

        onNodeWithTag("status_viewers_count", useUnmergedTree = true).assertTextEquals("7")
        onNodeWithContentDescription("Viewed by 7").assertIsDisplayed()
        onNodeWithTag("status_viewers_button").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `when the viewers sheet is shown then every viewer has a name and how long ago`() = runComposeUiTest {
        setContent {
            AppTheme {
                StatusViewersSheetContent(
                    listOf(
                        StatusViewerUi("bob", "Bob", null, "5m ago"),
                        StatusViewerUi("cara", "Cara", null, "2h ago"),
                    )
                )
            }
        }

        onNodeWithTag("status_viewers_title").assertTextEquals("Viewed by 2")
        onNodeWithText("Bob").assertIsDisplayed()
        onNodeWithText("5m ago").assertIsDisplayed()
        onNodeWithText("Cara").assertIsDisplayed()
        onNodeWithText("2h ago").assertIsDisplayed()
    }

    @Test
    fun `when nobody watched yet then the sheet says so`() = runComposeUiTest {
        setContent { AppTheme { StatusViewersSheetContent(emptyList()) } }

        onNodeWithTag("status_viewers_title").assertTextEquals("No views yet")
    }

    // --- Video, scoped to its composition ---

    @Test
    fun `when a video enters then it loads and plays only while running and its player is released when it leaves`() =
        runComposeUiTest {
            val players = mutableListOf<FakeMediaPlayer>()
            var running by mutableStateOf(false)
            var showVideo by mutableStateOf(true)
            val buffering = mutableListOf<Boolean>()

            setContent {
                CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                    if (showVideo) {
                        StatusVideoContent(
                            url = "https://cdn/v.mp4",
                            caption = null,
                            isRunning = running,
                            onBufferingChanged = { buffering += it }
                        )
                    }
                }
            }
            waitForIdle()

            val player = players.single()
            val load = player.dispatched.filterIsInstance<PlayerCommand.Load>().single()
            assertEquals("https://cdn/v.mp4", load.trackId)
            assertTrue(PlayerCommand.Play !in player.dispatched) // not running: stays paused
            assertEquals(false, buffering.last()) // the fake is ready at once

            running = true
            waitForIdle()
            assertTrue(PlayerCommand.Play in player.dispatched)

            running = false
            waitForIdle()
            assertEquals(PlayerCommand.Pause, player.dispatched.last())

            showVideo = false
            waitForIdle()
            assertEquals(1, player.dispatched.count { it == PlayerCommand.Release })
            assertEquals(1, players.size)
        }

    @Test
    fun `when two videos are shown one after the other then each has its own player`() = runComposeUiTest {
        val players = mutableListOf<FakeMediaPlayer>()
        var url by mutableStateOf("https://cdn/one.mp4")

        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { FakeMediaPlayer().also(players::add) }) {
                StatusVideoContent(url, caption = null, isRunning = true, onBufferingChanged = {})
            }
        }
        waitForIdle()
        url = "https://cdn/two.mp4"
        waitForIdle()

        assertEquals(2, players.size)
        assertEquals(1, players[0].dispatched.count { it == PlayerCommand.Release })
        assertEquals(
            "https://cdn/two.mp4",
            players[1].dispatched.filterIsInstance<PlayerCommand.Load>().single().trackId
        )
    }

    @Test
    fun `when video cannot be played here then a note is shown and the progress is not held`() = runComposeUiTest {
        val buffering = mutableListOf<Boolean>()

        setContent {
            CompositionLocalProvider(LocalStatusPlayerFactory provides { throw NotImplementedError() }) {
                StatusVideoContent("https://cdn/v.mp4", caption = "Look", isRunning = true, onBufferingChanged = { buffering += it })
            }
        }
        waitForIdle()

        onNodeWithText("Video playback is not supported here").assertIsDisplayed()
        onNodeWithText("Look").assertIsDisplayed()
        assertEquals(false, buffering.last())
    }
}
