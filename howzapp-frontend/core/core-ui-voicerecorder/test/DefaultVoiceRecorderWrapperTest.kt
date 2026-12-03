import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultVoiceRecorderWrapperTest {

    private class FakeEngine : NativeRecorderEngine {
        override val events = MutableSharedFlow<NativeRecorderEvent>(extraBufferCapacity = 32)
        val commands = mutableListOf<RecorderEngineCommand>()
        override fun dispatch(command: RecorderEngineCommand) {
            commands += command
        }
    }

    private class Fixture(val engine: FakeEngine, val wrapper: DefaultVoiceRecorderWrapper) {
        val state get() = wrapper.recordingState.value
    }

    private fun TestScope.fixture(config: RecorderConfig): Fixture {
        val engine = FakeEngine()
        var files = 0
        val wrapper = DefaultVoiceRecorderWrapper(
            engine = engine,
            newCacheFilePath = { "voice_${++files}.m4a" },
            mainDispatcher = StandardTestDispatcher(testScheduler),
            config = config,
        )
        runCurrent()
        return Fixture(engine, wrapper)
    }

    /** Starts a session and confirms it from the engine side; returns the engine's Start command. */
    private fun TestScope.start(f: Fixture): RecorderEngineCommand.Start {
        f.wrapper.dispatch(RecorderCommand.Start)
        runCurrent()
        val start = f.engine.commands.last() as RecorderEngineCommand.Start
        f.engine.events.tryEmit(NativeRecorderEvent.Started(start.sessionId, start.outputFilePath))
        runCurrent()
        return start
    }

    @Test
    fun `when the timeout is reached then recording stops and the file is kept`() = runTest {
        val f = fixture(RecorderConfig(timeoutMs = 1_000))
        val start = start(f)

        advanceTimeBy(500.milliseconds); runCurrent()
        assertEquals(RecorderStatus.RECORDING, f.state.status)
        assertEquals(500L, f.state.elapsedMs)

        advanceTimeBy(500.milliseconds); runCurrent()
        assertEquals(RecorderEngineCommand.Stop, f.engine.commands.last())

        f.engine.events.tryEmit(NativeRecorderEvent.Stopped)
        runCurrent()
        assertEquals(RecorderStatus.STOPPED, f.state.status)
        assertEquals(start.outputFilePath, f.state.cachedFilePath)
        assertEquals(1_000L, f.state.elapsedMs)

        advanceTimeBy(1.minutes); runCurrent()
        assertEquals(1, f.engine.commands.count { it == RecorderEngineCommand.Stop })
    }

    @Test
    fun `when paused then paused time does not count toward the timeout`() = runTest {
        val f = fixture(RecorderConfig(timeoutMs = 1_000))
        start(f)
        advanceTimeBy(600.milliseconds); runCurrent()

        f.wrapper.dispatch(RecorderCommand.Pause); runCurrent()
        f.engine.events.tryEmit(NativeRecorderEvent.Paused); runCurrent()
        advanceTimeBy(1.minutes); runCurrent()
        assertFalse(RecorderEngineCommand.Stop in f.engine.commands)
        assertEquals(600L, f.state.elapsedMs)

        f.wrapper.dispatch(RecorderCommand.Resume); runCurrent()
        f.engine.events.tryEmit(NativeRecorderEvent.Resumed); runCurrent()
        advanceTimeBy(300.milliseconds); runCurrent()
        assertFalse(RecorderEngineCommand.Stop in f.engine.commands)

        advanceTimeBy(100.milliseconds); runCurrent()
        assertEquals(RecorderEngineCommand.Stop, f.engine.commands.last())
    }

    @Test
    fun `when no timeout is set then recording runs until stopped`() = runTest {
        val f = fixture(RecorderConfig())
        val start = start(f)

        advanceTimeBy(30.minutes); runCurrent()
        assertFalse(RecorderEngineCommand.Stop in f.engine.commands)
        assertEquals(RecorderStatus.RECORDING, f.state.status)
        assertEquals(30.minutes.inWholeMilliseconds, f.state.elapsedMs)

        f.wrapper.dispatch(RecorderCommand.Stop); runCurrent()
        assertEquals(RecorderEngineCommand.Stop, f.engine.commands.last())
        f.engine.events.tryEmit(NativeRecorderEvent.Stopped); runCurrent()
        assertEquals(RecorderStatus.STOPPED, f.state.status)
        assertEquals(start.outputFilePath, f.state.cachedFilePath)
    }

    @Test
    fun `a timeout must be positive`() {
        assertFailsWith<IllegalArgumentException> { RecorderConfig(timeoutMs = 0) }
    }
}
