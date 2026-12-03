package com.techullurgy.howzapp.core.ui.camera

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCameraWrapperTest {

    private class FakeEngine : NativeCameraEngine {
        override val events = MutableSharedFlow<NativeCameraEvent>(extraBufferCapacity = 32)
        val commands = mutableListOf<CameraEngineCommand>()
        override fun dispatch(command: CameraEngineCommand) {
            commands += command
        }
    }

    private val bothLenses = CameraCapabilities(
        availableLenses = setOf(CameraLens.BACK, CameraLens.FRONT),
        hasFlash = true,
        minZoomRatio = 1f,
        maxZoomRatio = 8f,
    )

    private class Fixture(val engine: FakeEngine, val wrapper: DefaultCameraWrapper) {
        val state get() = wrapper.cameraState.value
    }

    private fun TestScope.fixture(config: CameraConfig = CameraConfig(maxVideoDurationMs = 1_000)): Fixture {
        val engine = FakeEngine()
        var files = 0
        val wrapper = DefaultCameraWrapper(
            engine = engine,
            newPhotoFilePath = { "photo_${++files}.jpg" },
            newVideoFilePath = { "video_${++files}.mp4" },
            config = config,
            mainDispatcher = StandardTestDispatcher(testScheduler),
        )
        runCurrent()
        return Fixture(engine, wrapper)
    }

    private fun TestScope.open(f: Fixture, capabilities: CameraCapabilities = bothLenses) {
        f.wrapper.dispatch(CameraCommand.Open)
        runCurrent()
        f.engine.events.tryEmit(NativeCameraEvent.Opened(CameraLens.BACK, capabilities))
        runCurrent()
    }

    @Test
    fun `when opened then the camera is ready with what it can do`() = runTest {
        val f = fixture()
        f.wrapper.dispatch(CameraCommand.Open)
        runCurrent()
        assertEquals(CameraStatus.OPENING, f.state.status)
        assertEquals(CameraEngineCommand.Open(CameraLens.BACK, CameraConfig(maxVideoDurationMs = 1_000)), f.engine.commands.single())

        f.engine.events.tryEmit(NativeCameraEvent.Opened(CameraLens.BACK, bothLenses))
        runCurrent()

        assertEquals(CameraStatus.READY, f.state.status)
        assertEquals(setOf(CameraLens.BACK, CameraLens.FRONT), f.state.availableLenses)
        assertTrue(f.state.hasFlash)
        assertEquals(8f, f.state.maxZoomRatio)
    }

    @Test
    fun `when a photo is taken then it uses the flash mode and is delivered until consumed`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.SetFlashMode(FlashMode.ON))
        f.wrapper.dispatch(CameraCommand.TakePhoto)
        runCurrent()

        assertEquals(CameraStatus.TAKING_PHOTO, f.state.status)
        val request = f.engine.commands.last() as CameraEngineCommand.TakePhoto
        assertEquals(FlashMode.ON, request.flashMode)

        f.engine.events.tryEmit(NativeCameraEvent.PhotoSaved(request.requestId + 99, "stale.jpg"))
        runCurrent()
        assertEquals(CameraStatus.TAKING_PHOTO, f.state.status) // another request's result is ignored

        f.engine.events.tryEmit(NativeCameraEvent.PhotoSaved(request.requestId, request.outputFilePath))
        runCurrent()
        assertEquals(CameraStatus.READY, f.state.status)
        assertEquals(CameraCapture.Photo(request.outputFilePath), f.state.lastCapture)

        f.wrapper.dispatch(CameraCommand.ConsumeCapture)
        runCurrent()
        assertNull(f.state.lastCapture)
    }

    @Test
    fun `when a recording reaches the limit then it is stopped and the clip is kept`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.StartRecording)
        runCurrent()
        val start = f.engine.commands.last() as CameraEngineCommand.StartRecording
        assertEquals(CameraStatus.RECORDING, f.state.status)

        f.engine.events.tryEmit(NativeCameraEvent.RecordingStarted(start.sessionId))
        runCurrent()
        advanceTimeBy(500.milliseconds); runCurrent()
        assertEquals(500L, f.state.recordingElapsedMs)

        advanceTimeBy(500.milliseconds); runCurrent()
        assertEquals(CameraEngineCommand.StopRecording, f.engine.commands.last())

        f.engine.events.tryEmit(NativeCameraEvent.VideoSaved(start.sessionId, start.outputFilePath, 1_000))
        runCurrent()
        assertEquals(CameraStatus.READY, f.state.status)
        assertEquals(0L, f.state.recordingElapsedMs)
        assertEquals(CameraCapture.Video(start.outputFilePath, 1_000), f.state.lastCapture)
    }

    @Test
    fun `when a recording is cancelled then nothing is delivered even if the engine reports a file`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.StartRecording)
        runCurrent()
        val start = f.engine.commands.last() as CameraEngineCommand.StartRecording

        f.wrapper.dispatch(CameraCommand.CancelRecording)
        runCurrent()
        assertEquals(CameraEngineCommand.CancelRecording, f.engine.commands.last())
        assertEquals(CameraStatus.READY, f.state.status)

        f.engine.events.tryEmit(NativeCameraEvent.VideoSaved(start.sessionId, start.outputFilePath, 300))
        runCurrent()
        assertNull(f.state.lastCapture)
    }

    @Test
    fun `when the camera closes during a recording then the recording is stopped first`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.StartRecording)
        f.wrapper.dispatch(CameraCommand.Close)
        runCurrent()

        assertEquals(
            listOf(CameraEngineCommand.StopRecording, CameraEngineCommand.Close),
            f.engine.commands.takeLast(2)
        )
    }

    @Test
    fun `when switching lens then the other camera opens and with one lens nothing happens`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.SwitchLens)
        runCurrent()
        assertEquals(CameraEngineCommand.SwitchLens(CameraLens.FRONT), f.engine.commands.last())
        assertEquals(CameraStatus.OPENING, f.state.status)

        f.engine.events.tryEmit(NativeCameraEvent.Opened(CameraLens.FRONT, bothLenses))
        runCurrent()
        assertEquals(CameraLens.FRONT, f.state.lens)
        assertEquals(CameraStatus.READY, f.state.status)

        val single = fixture()
        open(single, bothLenses.copy(availableLenses = setOf(CameraLens.BACK)))
        val before = single.engine.commands.size
        single.wrapper.dispatch(CameraCommand.SwitchLens)
        runCurrent()
        assertEquals(before, single.engine.commands.size)
    }

    @Test
    fun `when zooming or focusing then values are kept within range`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.SetZoomRatio(20f))
        f.wrapper.dispatch(CameraCommand.FocusAt(1.5f, -0.2f))
        runCurrent()

        assertEquals(8f, f.state.zoomRatio)
        assertEquals(
            listOf(CameraEngineCommand.SetZoomRatio(8f), CameraEngineCommand.FocusAt(1f, 0f)),
            f.engine.commands.takeLast(2)
        )
    }

    @Test
    fun `when the torch is toggled then the engine's report updates the state`() = runTest {
        val f = fixture()
        open(f)
        f.wrapper.dispatch(CameraCommand.SetTorch(true))
        runCurrent()
        assertEquals(CameraEngineCommand.SetTorch(true), f.engine.commands.last())

        f.engine.events.tryEmit(NativeCameraEvent.TorchChanged(true))
        runCurrent()
        assertTrue(f.state.torchEnabled)
    }

    @Test
    fun `when opening fails then the error is shown and an unsupported platform stays unsupported`() = runTest {
        val f = fixture()
        f.wrapper.dispatch(CameraCommand.Open)
        runCurrent()
        f.engine.events.tryEmit(NativeCameraEvent.Error(null, CameraError.PermissionDenied()))
        runCurrent()
        assertEquals(CameraStatus.CLOSED, f.state.status)
        assertEquals(CameraError.PermissionDenied(), f.state.error)

        f.wrapper.dispatch(CameraCommand.DismissError)
        runCurrent()
        assertNull(f.state.error)

        val desktop = fixture()
        desktop.wrapper.dispatch(CameraCommand.Open)
        runCurrent()
        desktop.engine.events.tryEmit(NativeCameraEvent.Error(null, CameraError.Unsupported()))
        runCurrent()
        assertEquals(CameraStatus.UNSUPPORTED, desktop.state.status)
    }
}
