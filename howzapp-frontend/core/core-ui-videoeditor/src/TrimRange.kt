package com.techullurgy.howzapp.core.ui.videoeditor

import androidx.compose.runtime.Immutable

/** The part of a video to keep, in milliseconds from its start; pass it to [TrimCommand.Trim]. */
@Immutable
data class TrimRange(val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = endMs - startMs

    /** Whether this keeps the whole video of [videoDurationMs] (so nothing needs trimming). */
    fun coversWhole(videoDurationMs: Long): Boolean = startMs <= 0L && endMs >= videoDurationMs

    companion object {
        /** The first [maxDurationMs] of a video of [videoDurationMs] (the whole video when shorter). */
        fun initial(videoDurationMs: Long, maxDurationMs: Long = Long.MAX_VALUE): TrimRange =
            TrimRange(0L, videoDurationMs.coerceAtMost(maxDurationMs).coerceAtLeast(0L))
    }
}

/**
 * The range with its start moved to [toMs]: kept inside the video, at least [minMs] before the end
 * and at most [maxMs] before it.
 */
internal fun TrimRange.withStart(toMs: Long, minMs: Long, maxMs: Long): TrimRange {
    val lowest = (endMs - maxMs).coerceAtLeast(0L)
    val highest = (endMs - minMs).coerceAtLeast(lowest)
    return copy(startMs = toMs.coerceIn(lowest, highest))
}

/** The range with its end moved to [toMs]: inside the video, [minMs]..[maxMs] after the start. */
internal fun TrimRange.withEnd(toMs: Long, videoDurationMs: Long, minMs: Long, maxMs: Long): TrimRange {
    val highest = (startMs + maxMs).coerceAtMost(videoDurationMs)
    val lowest = (startMs + minMs).coerceAtMost(highest)
    return copy(endMs = toMs.coerceIn(lowest, highest))
}

/** The same length moved by [byMs], kept inside the video. */
internal fun TrimRange.shiftedBy(byMs: Long, videoDurationMs: Long): TrimRange {
    val shift = byMs.coerceIn(-startMs, (videoDurationMs - endMs).coerceAtLeast(0L))
    return TrimRange(startMs + shift, endMs + shift)
}
