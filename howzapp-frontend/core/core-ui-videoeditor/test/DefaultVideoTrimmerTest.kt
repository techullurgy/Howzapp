package com.techullurgy.howzapp.core.ui.videoeditor

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultVideoTrimmerTest {

    private class Fixture(val engine: FakeVideoEditorEngine, val trimmer: DefaultVideoTrimmer) {
        val state get() = trimmer.trimState.value
    }

    private fun TestScope.fixture(): Fixture {
        val engine = FakeVideoEditorEngine()
        var files = 0
        val trimmer = DefaultVideoTrimmer(
            engine = engine,
            newOutputFilePath = { "trim_${++files}.mp4" },
            mainDispatcher = StandardTestDispatcher(testScheduler),
        )
        runCurrent()
        return Fixture(engine, trimmer)
    }

    @Test
    fun `when a trim finishes then the trimmed file path is delivered until consumed`() = runTest {
        val f = fixture()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", startMs = 1_000, endMs = 4_000))
        runCurrent()

        assertEquals(TrimStatus.TRIMMING, f.state.status)
        assertEquals(FakeVideoEditorEngine.TrimCall("in.mp4", 1_000, 4_000, "trim_1.mp4"), f.engine.trimCalls.single())

        f.engine.onProgress!!(0.5f)
        runCurrent()
        assertEquals(0.5f, f.state.progress)

        f.engine.trimResult.complete(3_000)
        runCurrent()
        assertEquals(TrimStatus.IDLE, f.state.status)
        assertNull(f.state.progress)
        assertEquals(TrimmedVideo("trim_1.mp4", 3_000), f.state.lastResult)

        f.trimmer.dispatch(TrimCommand.ConsumeResult)
        assertNull(f.state.lastResult)
    }

    @Test
    fun `when the range is invalid then nothing is trimmed and an error is shown`() = runTest {
        val f = fixture()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", startMs = 3_000, endMs = 3_000))
        runCurrent()

        assertTrue(f.engine.trimCalls.isEmpty())
        assertEquals(TrimStatus.IDLE, f.state.status)
        assertIs<VideoEditorError.InvalidRange>(f.state.error)

        f.trimmer.dispatch(TrimCommand.DismissError)
        assertNull(f.state.error)
    }

    @Test
    fun `when the engine fails then the error is shown`() = runTest {
        val f = fixture()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", 0, 1_000))
        runCurrent()
        f.engine.trimResult.completeExceptionally(VideoEditorException(VideoEditorError.TrimFailed("boom")))
        runCurrent()

        assertEquals(TrimStatus.IDLE, f.state.status)
        assertEquals(VideoEditorError.TrimFailed("boom"), f.state.error)
        assertNull(f.state.lastResult)
    }

    @Test
    fun `when cancelled then the engine trim is cancelled and no result arrives`() = runTest {
        val f = fixture()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", 0, 1_000))
        runCurrent()

        f.trimmer.dispatch(TrimCommand.Cancel)
        runCurrent()
        assertTrue(f.engine.trimCancelled)
        assertEquals(TrimStatus.IDLE, f.state.status)
        assertNull(f.state.lastResult)
        assertNull(f.state.error)
    }

    @Test
    fun `when a new trim starts then the running one is cancelled and only the new result arrives`() = runTest {
        val f = fixture()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", 0, 1_000))
        runCurrent()
        f.engine.trimResult = CompletableDeferred()
        f.trimmer.dispatch(TrimCommand.Trim("in.mp4", 2_000, 5_000))
        runCurrent()

        assertTrue(f.engine.trimCancelled)
        assertEquals("trim_2.mp4", f.engine.trimCalls.last().outputPath)
        f.engine.trimResult.complete(3_000)
        runCurrent()
        assertEquals(TrimmedVideo("trim_2.mp4", 3_000), f.state.lastResult)
    }
}
