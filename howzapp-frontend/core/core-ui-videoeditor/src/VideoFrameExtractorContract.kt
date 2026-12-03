package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.ImageBitmap

/** One thumbnail of the video at [timeMs] (milliseconds from the start). */
@Immutable
data class VideoFrame(val timeMs: Long, val image: ImageBitmap)

enum class FramesStatus {
    /** Nothing requested (or after [FramesCommand.Clear]). */
    IDLE,
    /** Frames are arriving one by one, in time order. */
    LOADING,
    /** All [VideoFramesState.frameCount] frames are in [VideoFramesState.frames]. */
    LOADED,
    /** See [VideoFramesState.error]; frames that arrived before the failure are kept. */
    FAILED,
}

/**
 * Immutable snapshot observed by the UI — what a video editor's timeline strip shows.
 *
 * @param sourcePath The video of the last [FramesCommand.Load].
 * @param durationMs Length of that video; 0 until it is known.
 * @param frameCount How many frames were requested: the number of slots in the strip.
 * @param frames     The frames extracted so far, in time order. Each arrives as soon as it is
 *                   decoded, so `frames[i]` fills slot `i` and slots `frames.size until frameCount`
 *                   are still loading.
 */
@Immutable
data class VideoFramesState(
    val status: FramesStatus = FramesStatus.IDLE,
    val sourcePath: String? = null,
    val durationMs: Long = 0L,
    val frameCount: Int = 0,
    val frames: List<VideoFrame> = emptyList(),
    val error: VideoEditorError? = null,
)

sealed interface FramesCommand {
    /**
     * Extract [frameCount] frames spread evenly over [sourcePath] — frame `i` is taken from the middle
     * of the `i`-th equal slice of the video — scaled to [frameHeightPx] pixels high (aspect kept).
     * Replaces a load that is still running.
     */
    data class Load(val sourcePath: String, val frameCount: Int, val frameHeightPx: Int = 160) : FramesCommand {
        init {
            require(frameCount > 0) { "frameCount must be positive, was $frameCount" }
            require(frameHeightPx > 0) { "frameHeightPx must be positive, was $frameHeightPx" }
        }
    }

    /** Stop loading and drop the frames. */
    data object Clear : FramesCommand

    /** Stop loading; the extractor cannot be used afterwards (e.g. `onDispose`). */
    data object Release : FramesCommand
}

/**
 * Main-thread safe: [dispatch] is meant to be called from the main thread (the state is updated
 * there) and never blocks it — the platform work runs on background threads.
 */
interface VideoFrameExtractor {
    /** Compose [State]: `val frames by extractor.framesState`. */
    val framesState: State<VideoFramesState>
    fun dispatch(command: FramesCommand)
}
