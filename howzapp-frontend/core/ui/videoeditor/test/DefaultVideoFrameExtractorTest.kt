package com.techullurgy.howzapp.core.ui.videoeditor

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultVideoFrameExtractorTest {

    private class Fixture(val engine: FakeVideoEditorEngine, val extractor: DefaultVideoFrameExtractor) {
        val state get() = extractor.framesState.value
    }

    private fun TestScope.fixture(): Fixture {
        val engine = FakeVideoEditorEngine()
        val extractor = DefaultVideoFrameExtractor(engine = engine, mainDispatcher = StandardTestDispatcher(testScheduler))
        runCurrent()
        return Fixture(engine, extractor)
    }

    @Test
    fun `frames are spread evenly with one from the middle of each slice`() {
        assertEquals(listOf(1_000L, 3_000L, 5_000L, 7_000L, 9_000L), frameTimestamps(10_000, 5))
        assertEquals(listOf(500L), frameTimestamps(1_000, 1))
        assertEquals(emptyList(), frameTimestamps(1_000, 0))
    }

    @Test
    fun `when loading then frames arrive one by one in time order`() = runTest {
        val f = fixture()
        f.extractor.dispatch(FramesCommand.Load("in.mp4", frameCount = 4, frameHeightPx = 120))
        runCurrent()

        assertEquals(FramesStatus.LOADING, f.state.status)
        assertEquals(10_000L, f.state.durationMs)
        assertEquals(4, f.state.frameCount)
        assertEquals(listOf(1_250L, 3_750L, 6_250L, 8_750L), f.engine.requestedTimes)
        assertEquals(120, f.engine.requestedHeight)
        assertTrue(f.state.frames.isEmpty())

        f.engine.frameResults.send(Result.success(Unit))
        runCurrent()
        assertEquals(listOf(1_250L), f.state.frames.map { it.timeMs })

        repeat(3) { f.engine.frameResults.send(Result.success(Unit)) }
        runCurrent()
        assertEquals(listOf(1_250L, 3_750L, 6_250L, 8_750L), f.state.frames.map { it.timeMs })
        assertEquals(FramesStatus.LOADED, f.state.status)
    }

    @Test
    fun `when extraction fails then the frames so far are kept with the error`() = runTest {
        val f = fixture()
        f.extractor.dispatch(FramesCommand.Load("in.mp4", frameCount = 3))
        runCurrent()
        f.engine.frameResults.send(Result.success(Unit))
        f.engine.frameResults.send(Result.failure(VideoEditorException(VideoEditorError.FrameExtractionFailed("decoder"))))
        runCurrent()

        assertEquals(FramesStatus.FAILED, f.state.status)
        assertEquals(1, f.state.frames.size)
        assertEquals(VideoEditorError.FrameExtractionFailed("decoder"), f.state.error)
    }

    @Test
    fun `when the video cannot be read then the load fails`() = runTest {
        val f = fixture()
        f.engine.durationError = VideoEditorException(VideoEditorError.Unsupported())
        f.extractor.dispatch(FramesCommand.Load("in.mp4", frameCount = 3))
        runCurrent()

        assertEquals(FramesStatus.FAILED, f.state.status)
        assertEquals(VideoEditorError.Unsupported(), f.state.error)
    }

    @Test
    fun `when another video is loaded then the old frames are dropped`() = runTest {
        val f = fixture()
        f.extractor.dispatch(FramesCommand.Load("a.mp4", frameCount = 2))
        runCurrent()
        f.engine.frameResults.send(Result.success(Unit))
        runCurrent()

        f.extractor.dispatch(FramesCommand.Load("b.mp4", frameCount = 5))
        runCurrent()
        assertEquals("b.mp4", f.state.sourcePath)
        assertEquals(5, f.state.frameCount)
        assertTrue(f.state.frames.isEmpty())

        f.extractor.dispatch(FramesCommand.Clear)
        runCurrent()
        assertEquals(VideoFramesState(), f.state)
    }

    @Test
    fun `a load needs at least one frame`() {
        assertFailsWith<IllegalArgumentException> { FramesCommand.Load("in.mp4", frameCount = 0) }
    }
}
