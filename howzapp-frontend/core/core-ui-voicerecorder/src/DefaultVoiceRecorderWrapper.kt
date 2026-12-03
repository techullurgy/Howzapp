
import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.State
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.Duration.Companion.milliseconds

private class RecorderStateKey : StateStoreKey<RecordingState>(defaultValue = RecordingState())

/**
 * Platform-agnostic [VoiceRecorderWrapper] that orchestrates recording state
 * through a Unidirectional Data Flow:
 *
 * ```
 * UI  ──dispatch(RecorderCommand)──▶  DefaultVoiceRecorderWrapper
 *                                             │
 *                                    NativeRecorderEngine.dispatch()
 *                                             │
 *                                    NativeRecorderEvent (SharedFlow)
 *                                             │
 *                                    StateStore.updateState()
 *                                             │
 *  UI  ◀──recordingState (Compose State)──────┘
 * ```
 *
 * ### Session isolation
 * Every [RecorderCommand.Start] increments an atomic [currentSessionId].
 * [NativeRecorderEvent.AmplitudeSnapshot] and [NativeRecorderEvent.Error] events
 * whose [sessionId] does not match are silently dropped, preventing stale updates
 * from a superseded session from polluting the current state.
 *
 * ### Elapsed time
 * A 100 ms ticker coroutine is started when the engine confirms [NativeRecorderEvent.Started]
 * and cancelled on [RecorderCommand.Pause], [RecorderCommand.Stop],
 * [RecorderCommand.Cancel], and [RecorderCommand.Release].
 *
 * ### Timeout
 * With [RecorderConfig.timeoutMs] set, the ticker stops the recording once that much time has
 * been recorded (paused time excluded) and the file is kept — the same as [RecorderCommand.Stop].
 * Without it, recording runs until stopped.
 *
 * ### Amplitude
 * Amplitude snapshots are pushed by the engine every ~100 ms while recording.
 * The wrapper relays them directly to [StateStore].
 *
 * @param engine        Platform-specific recorder engine (injected; testable via mock).
 * @param newCacheFilePath Generates the output file path for each new session.
 * @param stateStore    AppState [StateStore] — each wrapper instance uses its own
 *                      [RecorderStateKey] so multiple wrappers sharing a store
 *                      remain fully isolated.
 * @param mainDispatcher Dispatcher for the wrapper's coroutine scope (override in tests).
 * @param config         Recording configuration (sample rate, bit-rate, optional timeout).
 */
@OptIn(ExperimentalAtomicApi::class)
class DefaultVoiceRecorderWrapper internal constructor(
    val engine: NativeRecorderEngine,
    private val newCacheFilePath: () -> String,
    private val stateStore: StateStore = StateStore(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val config: RecorderConfig = RecorderConfig()
) : VoiceRecorderWrapper {

    /**
     * Public constructor for production use.
     * Platform context supplies the engine factory and cache-path generator.
     */
    constructor(
        context: RecorderPlatformContext,
        config: RecorderConfig = RecorderConfig(),
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
    ) : this(
        engine = provideNativeRecorderEngine(context),
        newCacheFilePath = context::newCacheFilePath,
        stateStore = StateStore(),
        config = config,
        mainDispatcher = mainDispatcher
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateKey = RecorderStateKey()

    override val recordingState: State<RecordingState> = stateStore.getState(stateKey)

    /**
     * Atomic generation counter. Incremented on every [RecorderCommand.Start],
     * [RecorderCommand.Stop], [RecorderCommand.Cancel], and [RecorderCommand.Release].
     * Used to filter stale [NativeRecorderEvent.AmplitudeSnapshot] and
     * [NativeRecorderEvent.Error] events from superseded sessions.
     */
    private val currentSessionId = AtomicInt(0)

    /** Elapsed recording time — owned by the wrapper ticker, not the engine. */
    private var elapsedMs: Long = 0L
    private var elapsedTickerJob: Job? = null

    /**
     * Output file path for the current session. Set in [dispatch] before the
     * engine command is sent so it is always available when [NativeRecorderEvent.Stopped]
     * is processed — even if the timeout fires before [NativeRecorderEvent.Started]
     * is collected.
     */
    private var currentFilePath: String? = null

    // ── Event fan-in ──────────────────────────────────────────────────────────

    init {
        scope.launch {
            engine.events.collect { event ->
                when (event) {
                    is NativeRecorderEvent.Started -> {
                        // Guard against events from a superseded session
                        if (event.sessionId != currentSessionId.load()) return@collect
                        // State was set optimistically to RECORDING in dispatch(Start);
                        // just start the elapsed ticker now that the engine confirmed start.
                        startElapsedTicker()
                    }

                    is NativeRecorderEvent.AmplitudeSnapshot -> {
                        if (event.sessionId != currentSessionId.load()) return@collect
                        stateStore.updateState(stateKey) { current ->
                            current.copy(amplitude = event.amplitude)
                        }
                    }

                    is NativeRecorderEvent.Paused -> {
                        stopElapsedTicker()
                        stateStore.updateState(stateKey) { current ->
                            current.copy(status = RecorderStatus.PAUSED)
                        }
                    }

                    is NativeRecorderEvent.Resumed -> {
                        stateStore.updateState(stateKey) { current ->
                            current.copy(status = RecorderStatus.RECORDING)
                        }
                        startElapsedTicker()
                    }

                    is NativeRecorderEvent.Stopped -> {
                        // Arrives for an explicit Stop and for the timeout alike.
                        stopElapsedTicker()
                        stateStore.updateState(stateKey) { current ->
                            current.copy(
                                status = RecorderStatus.STOPPED,
                                cachedFilePath = currentFilePath
                            )
                        }
                        currentFilePath = null
                    }

                    is NativeRecorderEvent.Cancelled -> {
                        elapsedMs = 0L
                        currentFilePath = null
                        stateStore.updateState(stateKey) { RecordingState() }
                    }

                    is NativeRecorderEvent.Error -> {
                        if (event.sessionId != currentSessionId.load()) return@collect
                        stopElapsedTicker()
                        stateStore.updateState(stateKey) { current ->
                            current.copy(
                                status = RecorderStatus.IDLE,
                                error = event.error
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Command dispatch ──────────────────────────────────────────────────────

    override fun dispatch(command: RecorderCommand) {
        scope.launch {
            when (command) {
                RecorderCommand.Start -> {
                    // Increment session before engine command so any in-flight
                    // amplitude/error events from the old session are dropped.
                    val newSessionId = currentSessionId.incrementAndFetch()
                    stopElapsedTicker()
                    elapsedMs = 0L

                    // Set file path BEFORE dispatching so Stopped can always read it,
                    // even if the timeout fires before Started is collected.
                    val path = newCacheFilePath()
                    currentFilePath = path

                    // Optimistic UI update — engine will confirm with Started event.
                    stateStore.updateState(stateKey) {
                        RecordingState(status = RecorderStatus.RECORDING)
                    }

                    engine.dispatch(
                        RecorderEngineCommand.Start(
                            sessionId = newSessionId,
                            outputFilePath = path,
                            config = config
                        )
                    )
                }

                RecorderCommand.Pause -> {
                    engine.dispatch(RecorderEngineCommand.Pause)
                }

                RecorderCommand.Resume -> {
                    engine.dispatch(RecorderEngineCommand.Resume)
                }

                RecorderCommand.Stop -> stopRecording()

                RecorderCommand.Cancel -> {
                    currentSessionId.incrementAndFetch()
                    stopElapsedTicker()
                    elapsedMs = 0L
                    currentFilePath = null
                    engine.dispatch(RecorderEngineCommand.Cancel)
                }

                RecorderCommand.Release -> {
                    currentSessionId.incrementAndFetch()
                    stopElapsedTicker()
                    engine.dispatch(RecorderEngineCommand.Release)
                    stateStore.updateState(stateKey) { RecordingState() }
                    scope.cancel()
                }
            }
        }
    }

    /** Used by [RecorderCommand.Stop] and by the [RecorderConfig.timeoutMs] limit. */
    private fun stopRecording() {
        // Increment to drop any trailing amplitude events from this session.
        currentSessionId.incrementAndFetch()
        stopElapsedTicker()
        engine.dispatch(RecorderEngineCommand.Stop)
    }

    // ── Elapsed ticker + timeout ──────────────────────────────────────────────

    /**
     * Idempotent — does nothing if a ticker is already active.
     * Updates [RecordingState.elapsedMs] every 100 ms and stops the recording once
     * [RecorderConfig.timeoutMs] (if set) is reached. Paused time is not counted.
     */
    private fun startElapsedTicker() {
        if (elapsedTickerJob?.isActive == true) return
        elapsedTickerJob = scope.launch {
            while (isActive) {
                delay(100.milliseconds)
                elapsedMs += 100L
                stateStore.updateState(stateKey) { current ->
                    current.copy(elapsedMs = elapsedMs)
                }
                val timeout = config.timeoutMs
                if (timeout != null && elapsedMs >= timeout) {
                    // The timeout keeps the recording: same as the user stopping it.
                    stopRecording()
                    return@launch
                }
            }
        }
    }

    private fun stopElapsedTicker() {
        elapsedTickerJob?.cancel()
        elapsedTickerJob = null
    }
}
