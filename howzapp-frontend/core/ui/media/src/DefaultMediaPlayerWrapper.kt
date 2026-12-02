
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
import provideNativePlayerEngine
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.Duration.Companion.milliseconds

private class PlayerInstanceStateKey : StateStoreKey<PlaybackState>(defaultValue = PlaybackState())

@OptIn(ExperimentalAtomicApi::class)
class DefaultMediaPlayerWrapper internal constructor(
    val engine: NativePlayerEngine,
    private val stateStore: StateStore = StateStore(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : MediaPlayerWrapper {
    constructor(
        context: MediaPlatformContext,
        config: PlayerConfig = PlayerConfig()
    ): this(
        stateStore = StateStore(),
        engine = provideNativePlayerEngine(context, config),
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateKey = PlayerInstanceStateKey()


    override val playbackState: State<PlaybackState> = stateStore.getState(stateKey)

    private val currentGenerationId = AtomicInt(0)
    private var tickerJob: Job? = null

    init {
        scope.launch {
            engine.events.collect { event ->
                if (event.generationId != currentGenerationId.load()) return@collect

                when (event) {
                    is NativePlayerEvent.StateChanged -> {
                        stateStore.updateState(stateKey) { current ->
                            current.copy(
                                status = event.status,
                                isPlaying = event.isPlaying,
                                isBuffering = event.status == PlaybackStatus.BUFFERING,
                                currentPositionMs = engine.currentPositionMs,
                                bufferedPositionMs = engine.bufferedPositionMs,
                                durationMs = event.durationMs,
                                playbackSpeed = event.playbackSpeed,
                                isMuted = event.isMuted
                            )
                        }
                        manageTicker(event.isPlaying)
                    }
                    is NativePlayerEvent.Error -> {
                        tickerJob?.cancel()
                        stateStore.updateState(stateKey) { current ->
                            current.copy(
                                isPlaying = false,
                                isBuffering = false,
                                status = PlaybackStatus.IDLE,
                                error = event.error
                            )
                        }
                    }
                }
            }
        }
    }

    override fun dispatch(command: PlayerCommand) {
        scope.launch {
            when (command) {
                is PlayerCommand.Load -> {
                    tickerJob?.cancel()
                    val nextGen = currentGenerationId.incrementAndFetch()
                    stateStore.updateState(stateKey) {
                        PlaybackState(
                            activeTrackId = command.trackId,
                            status = PlaybackStatus.BUFFERING,
                            isBuffering = true
                        )
                    }
                    engine.dispatch(
                        EngineCommand.Load(
                            generationId = nextGen,
                            request = command.request,
                            autoPlay = command.autoPlay
                        )
                    )
                }
                PlayerCommand.Play -> engine.dispatch(EngineCommand.Play)
                PlayerCommand.Pause -> engine.dispatch(EngineCommand.Pause)
                is PlayerCommand.SeekTo -> engine.dispatch(EngineCommand.SeekTo(command.positionMs))
                is PlayerCommand.SetSpeed -> engine.dispatch(EngineCommand.SetSpeed(command.speed))
                is PlayerCommand.SetMuted -> engine.dispatch(EngineCommand.SetMuted(command.muted))
                PlayerCommand.Stop -> {
                    currentGenerationId.incrementAndFetch()
                    tickerJob?.cancel()
                    engine.dispatch(EngineCommand.Stop)
                    stateStore.updateState(stateKey) { PlaybackState() }
                }
                PlayerCommand.Release -> {
                    currentGenerationId.incrementAndFetch()
                    tickerJob?.cancel()
                    engine.dispatch(EngineCommand.Release)
                    stateStore.updateState(stateKey) { PlaybackState() }
                    scope.cancel()
                }
            }
        }
    }

    private fun manageTicker(isPlaying: Boolean) {
        if (isPlaying) {
            if (tickerJob?.isActive == true) return
            tickerJob = scope.launch {
                while (isActive) {
                    stateStore.updateState(stateKey) { current ->
                        current.copy(
                            currentPositionMs = engine.currentPositionMs,
                            bufferedPositionMs = engine.bufferedPositionMs
                        )
                    }
                    delay(250.milliseconds)
                }
            }
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
    }
}