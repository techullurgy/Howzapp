package com.techullurgy.howzapp.feature.status.presentation.impl.creator

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.techullurgy.howzapp.core.files.PlatformFile
import com.techullurgy.howzapp.feature.status.domain.api.models.CreateStatusResult
import com.techullurgy.howzapp.feature.status.domain.api.models.LocalStatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusDraft
import com.techullurgy.howzapp.feature.status.domain.api.usecases.CreateStatusUseCase
import com.techullurgy.howzapp.feature.status.presentation.api.StatusCreatorStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StatusCreatorViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeFile(override val identifier: String, private val size: Long = 2_048) : PlatformFile {
        override suspend fun getSize(): Long = size
        override suspend fun readChunks(chunkSize: Int, onChunk: suspend (ByteArray, Int) -> Unit) = Unit
    }

    private class Fixture(val vm: StatusCreatorViewModel, val drafts: List<StatusDraft>, val closes: List<Unit>)

    private fun TestScope.fixture(
        start: StatusCreatorStart = StatusCreatorStart.CAMERA,
        result: CreateStatusResult = CreateStatusResult.Queued("o1"),
        savedState: SavedStateHandle = SavedStateHandle(),
    ): Fixture {
        val drafts = mutableListOf<StatusDraft>()
        val vm = StatusCreatorViewModel(
            createStatusUseCase = object : CreateStatusUseCase {
                override suspend fun invoke(draft: StatusDraft): CreateStatusResult {
                    drafts += draft
                    return result
                }
            },
            start = start,
            savedStateHandle = savedState,
            resolveFile = { FakeFile(it) },
        )
        val closes = mutableListOf<Unit>()
        backgroundScope.launch { vm.state.collect {} }
        backgroundScope.launch { vm.closeEvents.collect { closes += it } }
        runCurrent()
        return Fixture(vm, drafts, closes)
    }

    private val Fixture.step get() = vm.state.value.step

    @Test
    fun `the creator opens in the requested mode and switches with the tabs`() = runTest {
        val saved = SavedStateHandle()
        val f = fixture(start = StatusCreatorStart.AUDIO, savedState = saved)
        assertEquals(CreatorStep.Capture(CaptureMode.AUDIO), f.step)

        f.vm.onModeSelected(CaptureMode.TEXT)
        assertEquals(CreatorStep.Capture(CaptureMode.TEXT), f.step)

        // After process death it reopens on the last mode, not the start mode.
        assertEquals(CreatorStep.Capture(CaptureMode.TEXT), fixture(start = StatusCreatorStart.AUDIO, savedState = saved).step)
    }

    @Test
    fun `a text status is posted with the chosen background and the creator closes`() = runTest {
        val f = fixture(start = StatusCreatorStart.TEXT)
        assertFalse(f.vm.state.value.canPostText)

        f.vm.statusText.setTextAndPlaceCursorAtEnd("  Good morning  ")
        Snapshot.sendApplyNotifications()
        runCurrent()
        assertTrue(f.vm.state.value.canPostText)

        f.vm.onNextBackground()
        f.vm.onPostText()
        runCurrent()

        assertEquals(listOf<StatusDraft>(StatusDraft.Text("Good morning", StatusTextBackgrounds[1])), f.drafts)
        assertEquals(1, f.closes.size)
        assertEquals("", f.vm.statusText.text.toString())
    }

    @Test
    fun `a camera photo is reviewed and posted with its caption`() = runTest {
        val f = fixture()
        f.vm.onPhotoCaptured("/cache/camera/IMG_1.jpg")
        assertEquals(CreatorStep.ReviewImage("/cache/camera/IMG_1.jpg"), f.step)

        f.vm.caption.setTextAndPlaceCursorAtEnd("Sunset")
        f.vm.onPostImage()
        runCurrent()

        assertEquals(
            listOf<StatusDraft>(StatusDraft.Image(LocalStatusMedia("/cache/camera/IMG_1.jpg", "image/jpeg", 2_048), "Sunset")),
            f.drafts
        )
        assertEquals(1, f.closes.size)
    }

    @Test
    fun `a gallery video is reviewed and its trimmed copy is posted`() = runTest {
        val f = fixture()
        f.vm.onVideoPicked(FakeFile("content://media/video/7"))
        assertEquals(CreatorStep.ReviewVideo("content://media/video/7", knownDurationMs = null), f.step)

        f.vm.onPostVideo("/cache/videoeditor/TRIM_1.mov", durationMs = 29_600)
        runCurrent()

        assertEquals(
            listOf<StatusDraft>(
                StatusDraft.Video(LocalStatusMedia("/cache/videoeditor/TRIM_1.mov", "video/quicktime", 2_048), durationSeconds = 30, caption = "")
            ),
            f.drafts
        )
    }

    @Test
    fun `a camera video keeps its known length for the review`() = runTest {
        val f = fixture()
        f.vm.onVideoCaptured("/cache/camera/VID_1.mp4", durationMs = 12_000)
        assertEquals(CreatorStep.ReviewVideo("/cache/camera/VID_1.mp4", knownDurationMs = 12_000), f.step)
    }

    @Test
    fun `a voice recording is reviewed and posted as an audio status`() = runTest {
        val f = fixture(start = StatusCreatorStart.AUDIO)
        f.vm.onAudioRecorded("/cache/rec_1.m4a", durationMs = 12_400)
        assertEquals(CreatorStep.ReviewAudio("/cache/rec_1.m4a", 12_400), f.step)

        f.vm.onPostAudio()
        runCurrent()

        assertEquals(
            listOf<StatusDraft>(StatusDraft.Audio(LocalStatusMedia("/cache/rec_1.m4a", "audio/mp4", 2_048), durationSeconds = 12)),
            f.drafts
        )
        assertEquals(1, f.closes.size)
    }

    @Test
    fun `leaving a review goes back to the capture mode it came from and drops the caption`() = runTest {
        val f = fixture()
        f.vm.onAudioRecorded("/cache/rec_1.m4a", durationMs = 5_000)
        f.vm.onBackToCapture()
        assertEquals(CreatorStep.Capture(CaptureMode.AUDIO), f.step)

        f.vm.onPhotoCaptured("/cache/IMG.jpg")
        f.vm.caption.setTextAndPlaceCursorAtEnd("draft")
        f.vm.onBackToCapture()
        assertEquals(CreatorStep.Capture(CaptureMode.CAMERA), f.step)
        assertEquals("", f.vm.caption.text.toString())
    }

    @Test
    fun `when a status is still posting then the user is told and the creator stays open`() = runTest {
        val f = fixture(result = CreateStatusResult.AlreadyInProgress)
        f.vm.onAudioRecorded("/cache/rec_1.m4a", durationMs = 5_000)
        f.vm.onPostAudio()
        runCurrent()

        assertTrue(f.vm.state.value.message!!.contains("still posting"))
        assertTrue(f.closes.isEmpty())
        assertFalse(f.vm.state.value.isPosting)

        f.vm.onMessageShown()
        assertNull(f.vm.state.value.message)
    }

    @Test
    fun `media types come from the file extension and lengths round to whole seconds within the limit`() {
        assertEquals("video/quicktime", mimeTypeOf("/tmp/TRIM_1.mov", "video/mp4"))
        assertEquals("image/jpeg", mimeTypeOf("file:///a/IMG.JPG", "image/*"))
        assertEquals("video/mp4", mimeTypeOf("content://media/external/video/42", "video/mp4"))
        assertEquals(1, 200L.toWholeSeconds(30))
        assertEquals(12, 12_400L.toWholeSeconds(30))
        assertEquals(30, 30_300L.toWholeSeconds(30))
    }
}
