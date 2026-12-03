import androidx.appstate.statestore.StateStore
import androidx.appstate.transform.testing.TransformTestScope
import androidx.appstate.transform.testing.transformTest
import dev.mokkery.MockMode.autoUnit
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class DefaultMediaPlayerWrapperTest {
    @Test
    fun `dispatches load and playback control commands to engine in order`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val engine = mockEngine(eventFlow)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )
        val request = MediaRequest.Video(
            url = "https://example.com/video.mp4",
            headers = mapOf("Authorization" to "Bearer token")
        )

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = request, autoPlay = false))
        settleState()

        assertEquals(
            PlaybackState(
                activeTrackId = "track-1",
                status = PlaybackStatus.BUFFERING,
                isBuffering = true
            ),
            wrapper.playbackState.value
        )
        wrapper.dispatch(PlayerCommand.Play)
        wrapper.dispatch(PlayerCommand.Pause)
        wrapper.dispatch(PlayerCommand.SeekTo(positionMs = 12_345L))
        wrapper.dispatch(PlayerCommand.SetSpeed(speed = 1.5f))
        wrapper.dispatch(PlayerCommand.SetMuted(muted = true))
        settleState()

        verify(VerifyMode.order) {
            engine.dispatch(EngineCommand.Load(generationId = 1, request = request, autoPlay = false))
            engine.dispatch(EngineCommand.Play)
            engine.dispatch(EngineCommand.Pause)
            engine.dispatch(EngineCommand.SeekTo(positionMs = 12_345L))
            engine.dispatch(EngineCommand.SetSpeed(speed = 1.5f))
            engine.dispatch(EngineCommand.SetMuted(muted = true))
        }
    }

    @Test
    fun `stop and release reset playback state and increment generation id`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val engine = mockEngine(eventFlow)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )
        val playbackState = wrapper.playbackState

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()
        assertEquals("track-1", playbackState.value.activeTrackId)

        wrapper.dispatch(PlayerCommand.Stop)
        settleState()
        assertEquals(PlaybackState(), playbackState.value)

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-2", request = MediaRequest.Audio("audio-2")))
        settleState()
        assertEquals("track-2", playbackState.value.activeTrackId)

        wrapper.dispatch(PlayerCommand.Release)
        settleState()
        assertEquals(PlaybackState(), playbackState.value)

        verify(VerifyMode.order) {
            engine.dispatch(
                EngineCommand.Load(
                    generationId = 1,
                    request = MediaRequest.Audio("audio-1"),
                    autoPlay = true
                )
            )
            engine.dispatch(EngineCommand.Stop)
            engine.dispatch(
                EngineCommand.Load(
                    generationId = 3,
                    request = MediaRequest.Audio("audio-2"),
                    autoPlay = true
                )
            )
            engine.dispatch(EngineCommand.Release)
        }
    }

    @Test
    fun `state changed and error events update playback state and positions`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val positions = EnginePositions()
        val engine = mockEngine(eventFlow, positions)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )
        val playbackState = wrapper.playbackState

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()

        positions.currentPositionMs = 125L
        positions.bufferedPositionMs = 450L
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.BUFFERING,
                isPlaying = false,
                durationMs = 2_000L,
                playbackSpeed = 1.25f,
                isMuted = true
            )
        )
        settleState()

        assertEquals(
            PlaybackState(
                activeTrackId = "track-1",
                status = PlaybackStatus.BUFFERING,
                isBuffering = true,
                currentPositionMs = 125L,
                bufferedPositionMs = 450L,
                durationMs = 2_000L,
                playbackSpeed = 1.25f,
                isMuted = true
            ),
            playbackState.value
        )

        positions.currentPositionMs = 300L
        positions.bufferedPositionMs = 700L
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 2_000L,
                playbackSpeed = 1.5f,
                isMuted = false
            )
        )
        settleState()

        val readyState = PlaybackState(
            activeTrackId = "track-1",
            isPlaying = true,
            status = PlaybackStatus.READY,
            currentPositionMs = 300L,
            bufferedPositionMs = 700L,
            durationMs = 2_000L,
            playbackSpeed = 1.5f,
            isMuted = false
        )
        assertEquals(readyState, playbackState.value)

        val error = PlayerError.Network("Network unavailable")
        eventFlow.emit(NativePlayerEvent.Error(generationId = 1, error = error))
        settleState()

        assertEquals(
            readyState.copy(
                isPlaying = false,
                status = PlaybackStatus.IDLE,
                error = error
            ),
            playbackState.value
        )
    }

    @Test
    fun `ignores stale events from previous load generation`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val engine = mockEngine(eventFlow)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )
        val playbackState = wrapper.playbackState

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 1_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-2", request = MediaRequest.Audio("audio-2")))
        settleState()
        val secondTrackBufferingState = PlaybackState(
            activeTrackId = "track-2",
            status = PlaybackStatus.BUFFERING,
            isBuffering = true
        )
        assertEquals(secondTrackBufferingState, playbackState.value)

        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 9_000L,
                playbackSpeed = 2.0f,
                isMuted = true
            )
        )
        settleState()
        eventFlow.emit(
            NativePlayerEvent.Error(
                generationId = 1,
                error = PlayerError.Unknown("Stale error")
            )
        )
        settleState()

        assertEquals(secondTrackBufferingState, playbackState.value)
    }

    @Test
    fun `position ticker polls every 250ms while playing and stops on pause or error`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val positions = EnginePositions(currentPositionMs = 100L, bufferedPositionMs = 300L)
        val engine = mockEngine(eventFlow, positions)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )
        val playbackState = wrapper.playbackState

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 1_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()
        assertEquals(100L, playbackState.value.currentPositionMs)
        assertEquals(300L, playbackState.value.bufferedPositionMs)

        positions.currentPositionMs = 200L
        positions.bufferedPositionMs = 400L
        advanceTimeBy(249.milliseconds)
        settleState()
        assertEquals(100L, playbackState.value.currentPositionMs)
        advanceTimeBy(1.milliseconds)
        settleState()
        assertEquals(200L, playbackState.value.currentPositionMs)
        assertEquals(400L, playbackState.value.bufferedPositionMs)

        wrapper.dispatch(PlayerCommand.Pause)
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = false,
                durationMs = 1_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()
        positions.currentPositionMs = 500L
        positions.bufferedPositionMs = 800L
        advanceTimeBy(500.milliseconds)
        settleState()
        assertEquals(200L, playbackState.value.currentPositionMs)
        assertEquals(400L, playbackState.value.bufferedPositionMs)

        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 1_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()
        assertEquals(500L, playbackState.value.currentPositionMs)
        positions.currentPositionMs = 900L
        positions.bufferedPositionMs = 1_200L
        eventFlow.emit(
            NativePlayerEvent.Error(
                generationId = 1,
                error = PlayerError.Network("Playback interrupted")
            )
        )
        settleState()
        advanceTimeBy(500.milliseconds)
        settleState()
        assertEquals(500L, playbackState.value.currentPositionMs)
        assertEquals(800L, playbackState.value.bufferedPositionMs)
    }

    @Test
    fun `position ticker stops immediately on stop and release`() = transformTest {
        for (command in listOf(PlayerCommand.Stop, PlayerCommand.Release)) {
            val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
            val positions = EnginePositions(currentPositionMs = 100L, bufferedPositionMs = 300L)
            val engine = mockEngine(eventFlow, positions)
            val wrapper = DefaultMediaPlayerWrapper(
                engine = engine,
                stateStore = StateStore(),
                mainDispatcher = testDispatcher
            )
            val playbackState = wrapper.playbackState

            advance()

            wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
            settleState()
            eventFlow.emit(
                NativePlayerEvent.StateChanged(
                    generationId = 1,
                    status = PlaybackStatus.READY,
                    isPlaying = true,
                    durationMs = 1_000L,
                    playbackSpeed = 1.0f,
                    isMuted = false
                )
            )
            settleState()
            assertEquals(100L, playbackState.value.currentPositionMs)

            wrapper.dispatch(command)
            settleState()
            assertEquals(PlaybackState(), playbackState.value)

            positions.currentPositionMs = 900L
            positions.bufferedPositionMs = 1_200L
            advanceTimeBy(500.milliseconds)
            settleState()

            assertEquals(PlaybackState(), playbackState.value)
        }
    }

    @Test
    fun `ignores commands and events after player is released`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val engine = mockEngine(eventFlow)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()
        wrapper.dispatch(PlayerCommand.Release)
        settleState()

        // Attempt commands and events after scope cancellation
        wrapper.dispatch(PlayerCommand.Play)
        wrapper.dispatch(PlayerCommand.Load(trackId = "track-2", request = MediaRequest.Audio("audio-2")))
        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 2,
                status = PlaybackStatus.READY,
                isPlaying = true,
                durationMs = 1_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()

        assertEquals(PlaybackState(), wrapper.playbackState.value)
        verify(VerifyMode.order) {
            engine.dispatch(
                EngineCommand.Load(
                    generationId = 1,
                    request = MediaRequest.Audio("audio-1"),
                    autoPlay = true
                )
            )
            engine.dispatch(EngineCommand.Release)
        }
    }

    @Test
    fun `duplicate playing events do not spawn multiple position tickers`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val positions = EnginePositions(currentPositionMs = 100L, bufferedPositionMs = 200L)
        val engine = mockEngine(eventFlow, positions)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()

        val playingEvent = NativePlayerEvent.StateChanged(
            generationId = 1,
            status = PlaybackStatus.READY,
            isPlaying = true,
            durationMs = 5_000L,
            playbackSpeed = 1.0f,
            isMuted = false
        )

        // Emit twice with 100ms gap
        eventFlow.emit(playingEvent)
        settleState()
        advanceTimeBy(100.milliseconds)
        eventFlow.emit(playingEvent)
        settleState()

        // Advance 149ms (249ms since first event, 149ms since second) -> neither should have ticked yet
        positions.currentPositionMs = 350L
        advanceTimeBy(149.milliseconds)
        settleState()
        assertEquals(100L, wrapper.playbackState.value.currentPositionMs)

        // Advance 1ms (250ms since first event) -> first ticker fires cleanly
        advanceTimeBy(1.milliseconds)
        settleState()
        assertEquals(350L, wrapper.playbackState.value.currentPositionMs)

        // Stop/Release so the infinite tickerJob is canceled before transformTest exits
        wrapper.dispatch(PlayerCommand.Release)
        settleState()
    }

    @Test
    fun `isolates playback state across multiple wrappers sharing state store`() = transformTest {
        val sharedStore = StateStore()
        val flow1 = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val flow2 = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)

        val wrapper1 = DefaultMediaPlayerWrapper(
            engine = mockEngine(flow1),
            stateStore = sharedStore,
            mainDispatcher = testDispatcher
        )
        val wrapper2 = DefaultMediaPlayerWrapper(
            engine = mockEngine(flow2),
            stateStore = sharedStore,
            mainDispatcher = testDispatcher
        )

        advance()

        wrapper1.dispatch(PlayerCommand.Load(trackId = "track-A", request = MediaRequest.Audio("a")))
        wrapper2.dispatch(PlayerCommand.Load(trackId = "track-B", request = MediaRequest.Audio("b")))
        settleState()

        assertEquals("track-A", wrapper1.playbackState.value.activeTrackId)
        assertEquals("track-B", wrapper2.playbackState.value.activeTrackId)
    }

    @Test
    fun `mid playback buffering updates is buffering while keeping ticker active`() = transformTest {
        val eventFlow = MutableSharedFlow<NativePlayerEvent>(extraBufferCapacity = 1)
        val engine = mockEngine(eventFlow)
        val wrapper = DefaultMediaPlayerWrapper(
            engine = engine,
            stateStore = StateStore(),
            mainDispatcher = testDispatcher
        )

        advance()

        wrapper.dispatch(PlayerCommand.Load(trackId = "track-1", request = MediaRequest.Audio("audio-1")))
        settleState()

        eventFlow.emit(
            NativePlayerEvent.StateChanged(
                generationId = 1,
                status = PlaybackStatus.BUFFERING,
                isPlaying = true,
                durationMs = 2_000L,
                playbackSpeed = 1.0f,
                isMuted = false
            )
        )
        settleState()

        assertEquals(true, wrapper.playbackState.value.isBuffering)
        assertEquals(true, wrapper.playbackState.value.isPlaying)
        assertEquals(PlaybackStatus.BUFFERING, wrapper.playbackState.value.status)

        // Stop/Release so the infinite tickerJob is canceled before transformTest exits
        wrapper.dispatch(PlayerCommand.Release)
        settleState()
    }

    private fun TransformTestScope.settleState() {
        advance()
        advance()
    }

    private fun mockEngine(
        eventFlow: MutableSharedFlow<NativePlayerEvent>,
        positions: EnginePositions = EnginePositions()
    ): NativePlayerEngine =
        mock(autoUnit) {
            every { events } returns eventFlow
            every { currentPositionMs } calls { positions.currentPositionMs }
            every { bufferedPositionMs } calls { positions.bufferedPositionMs }
        }

}

private data class EnginePositions(
    var currentPositionMs: Long = 0L,
    var bufferedPositionMs: Long = 0L
)