package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.appstate.statestore.StateStore
import androidx.appstate.statestore.StateStoreKey
import androidx.compose.runtime.State
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private class TrimStateKey : StateStoreKey<VideoTrimState>(defaultValue = VideoTrimState())

/**
 * Platform-agnostic [VideoTrimmer]:
 *
 * ```
 * UI ──dispatch(TrimCommand.Trim)──▶ DefaultVideoTrimmer ──trim()──▶ NativeVideoEditorEngine
 * UI ◀──trimState (Compose State)── StateStore ◀── progress / TrimmedVideo / error ──┘
 * ```
 *
 * One trim runs at a time, as a coroutine: [TrimCommand.Cancel], a new [TrimCommand.Trim] and
 * [TrimCommand.Release] cancel it, which cancels the native export and deletes its partial file.
 * All state changes run on [mainDispatcher].
 */
class DefaultVideoTrimmer internal constructor(
    private val engine: NativeVideoEditorEngine,
    private val newOutputFilePath: () -> String,
    private val stateStore: StateStore = StateStore(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : VideoTrimmer {

    /** Production constructor: the platform context supplies the engine and the output file paths. */
    constructor(
        context: VideoEditorPlatformContext,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    ) : this(
        engine = provideNativeVideoEditorEngine(context),
        newOutputFilePath = context::newTrimmedVideoFilePath,
        mainDispatcher = mainDispatcher,
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateKey = TrimStateKey()
    private var trimJob: Job? = null

    override val trimState: State<VideoTrimState> = stateStore.getState(stateKey)

    private fun update(transform: (VideoTrimState) -> VideoTrimState) {
        stateStore.updateState(stateKey) { transform(it) }
    }

    override fun dispatch(command: TrimCommand) {
        when (command) {
            is TrimCommand.Trim -> start(command)
            TrimCommand.Cancel -> {
                trimJob?.cancel()
                trimJob = null
                update { it.copy(status = TrimStatus.IDLE, progress = null) }
            }
            TrimCommand.ConsumeResult -> update { it.copy(lastResult = null) }
            TrimCommand.DismissError -> update { it.copy(error = null) }
            TrimCommand.Release -> {
                trimJob?.cancel()
                trimJob = null
                update { VideoTrimState() }
                scope.cancel()
            }
        }
    }

    private fun start(command: TrimCommand.Trim) {
        trimJob?.cancel()
        if (command.startMs < 0 || command.endMs <= command.startMs) {
            trimJob = null
            update {
                it.copy(
                    status = TrimStatus.IDLE,
                    progress = null,
                    error = VideoEditorError.InvalidRange("Invalid trim range ${command.startMs}..${command.endMs} ms"),
                )
            }
            return
        }
        update { it.copy(status = TrimStatus.TRIMMING, progress = 0f, error = null) }
        trimJob = scope.launch {
            val thisJob = coroutineContext[Job]!!
            val outcome = try {
                val outputPath = newOutputFilePath()
                val durationMs = engine.trim(
                    sourcePath = command.sourcePath,
                    startMs = command.startMs,
                    endMs = command.endMs,
                    outputPath = outputPath,
                    onProgress = { progress ->
                        // Engines may report from another thread; hop to the main dispatcher.
                        scope.launch { if (thisJob.isActive) update { it.copy(progress = progress.coerceIn(0f, 1f)) } }
                    },
                )
                Result.success(TrimmedVideo(outputPath, durationMs))
            } catch (e: CancellationException) {
                throw e
            } catch (e: VideoEditorException) {
                Result.failure(e)
            } catch (e: Exception) {
                Result.failure(VideoEditorException(VideoEditorError.TrimFailed(e.message ?: "Trim failed"), e))
            }
            ensureActive() // a superseded trim must not touch the state
            trimJob = null
            update { state ->
                outcome.fold(
                    onSuccess = { state.copy(status = TrimStatus.IDLE, progress = null, lastResult = it) },
                    onFailure = { state.copy(status = TrimStatus.IDLE, progress = null, error = (it as VideoEditorException).error) },
                )
            }
        }
    }
}
