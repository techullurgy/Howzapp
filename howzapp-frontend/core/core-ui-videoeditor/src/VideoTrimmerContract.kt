package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State

enum class TrimStatus {
    /** Nothing running; ready for [TrimCommand.Trim]. */
    IDLE,
    TRIMMING,
}

/** A finished trim; stays in [VideoTrimState.lastResult] until [TrimCommand.ConsumeResult]. */
data class TrimmedVideo(val filePath: String, val durationMs: Long)

/**
 * Immutable snapshot observed by the UI.
 *
 * @param progress   0..1 while [TrimStatus.TRIMMING], when the platform reports it; otherwise null.
 * @param lastResult The trimmed file of the last successful trim.
 * @param error      Last error, if any; cleared by [TrimCommand.DismissError] or the next trim.
 */
@Immutable
data class VideoTrimState(
    val status: TrimStatus = TrimStatus.IDLE,
    val progress: Float? = null,
    val lastResult: TrimmedVideo? = null,
    val error: VideoEditorError? = null,
) {
    val isTrimming: Boolean get() = status == TrimStatus.TRIMMING
}

sealed interface TrimCommand {
    /**
     * Cut [sourcePath] down to [startMs]..[endMs] (milliseconds from the start of the video) into a
     * new file in the platform cache. An [endMs] past the end of the video is clamped to it.
     * Replaces a trim that is still running (that one is cancelled and its file deleted).
     * On success the file arrives as [VideoTrimState.lastResult].
     */
    data class Trim(val sourcePath: String, val startMs: Long, val endMs: Long) : TrimCommand

    /** Stop the running trim and delete its partial file. */
    data object Cancel : TrimCommand

    /** The UI handled [VideoTrimState.lastResult]. */
    data object ConsumeResult : TrimCommand

    data object DismissError : TrimCommand

    /** Cancel any running trim; the trimmer cannot be used afterwards (e.g. `onDispose`). */
    data object Release : TrimCommand
}

/**
 * Main-thread safe: [dispatch] is meant to be called from the main thread (the state is updated
 * there) and never blocks it — the platform work runs on background threads.
 */
interface VideoTrimmer {
    /** Compose [State]: `val state by trimmer.trimState`. */
    val trimState: State<VideoTrimState>
    fun dispatch(command: TrimCommand)
}
