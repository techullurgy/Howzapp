package com.techullurgy.howzapp.feature.status.presentation.impl.common

/** A length as a clock: "0:07", "1:30". */
internal fun formatClock(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
