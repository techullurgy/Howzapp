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
import kotlinx.coroutines.launch

private class FramesStateKey : StateStoreKey<VideoFramesState>(defaultValue = VideoFramesState())

/**
 * Platform-agnostic [VideoFrameExtractor]: reads the video's length, picks [frameTimestamps] and
 * appends each frame to [VideoFramesState.frames] as the engine decodes it, so a timeline strip
 * fills in from left to right.
 *
 * One load runs at a time; [FramesCommand.Load], [FramesCommand.Clear] and [FramesCommand.Release]
 * cancel the running one. All state changes run on [mainDispatcher].
 */
class DefaultVideoFrameExtractor internal constructor(
    private val engine: NativeVideoEditorEngine,
    private val stateStore: StateStore = StateStore(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : VideoFrameExtractor {

    /** Production constructor: the platform context supplies the engine. */
    constructor(
        context: VideoEditorPlatformContext,
        mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    ) : this(
        engine = provideNativeVideoEditorEngine(context),
        mainDispatcher = mainDispatcher,
    )

    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateKey = FramesStateKey()
    private var loadJob: Job? = null

    override val framesState: State<VideoFramesState> = stateStore.getState(stateKey)

    private fun update(transform: (VideoFramesState) -> VideoFramesState) {
        stateStore.updateState(stateKey) { transform(it) }
    }

    override fun dispatch(command: FramesCommand) {
        loadJob?.cancel()
        loadJob = null
        when (command) {
            is FramesCommand.Load -> load(command)
            FramesCommand.Clear -> update { VideoFramesState() }
            FramesCommand.Release -> {
                update { VideoFramesState() }
                scope.cancel()
            }
        }
    }

    private fun load(command: FramesCommand.Load) {
        update {
            VideoFramesState(status = FramesStatus.LOADING, sourcePath = command.sourcePath, frameCount = command.frameCount)
        }
        loadJob = scope.launch {
            try {
                val durationMs = engine.durationMs(command.sourcePath)
                update { it.copy(durationMs = durationMs) }
                engine.extractFrames(command.sourcePath, frameTimestamps(durationMs, command.frameCount), command.frameHeightPx)
                    .collect { frame -> update { it.copy(frames = it.frames + frame) } }
                update { it.copy(status = FramesStatus.LOADED) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = (e as? VideoEditorException)?.error
                    ?: VideoEditorError.FrameExtractionFailed(e.message ?: "Frame extraction failed")
                update { it.copy(status = FramesStatus.FAILED, error = error) }
            }
        }
    }
}

/**
 * [count] timestamps spread evenly over a video of [durationMs]: the middle of each of [count] equal
 * slices, so every frame represents the part of the timeline its strip slot covers.
 */
internal fun frameTimestamps(durationMs: Long, count: Int): List<Long> {
    if (count <= 0) return emptyList()
    val duration = durationMs.coerceAtLeast(0L)
    return List(count) { i -> (duration * (2L * i + 1)) / (2L * count) }
}
