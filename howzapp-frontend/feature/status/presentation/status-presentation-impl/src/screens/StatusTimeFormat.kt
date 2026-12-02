package com.techullurgy.howzapp.feature.status.presentation.impl.screens

import kotlin.time.Instant

/** "just now", "5m ago", "3h ago" — statuses live 24 hours, so hours are the largest unit. */
internal fun formatElapsed(from: Instant, now: Instant): String {
    val elapsed = now - from
    return when {
        elapsed.inWholeMinutes < 1 -> "just now"
        elapsed.inWholeMinutes < 60 -> "${elapsed.inWholeMinutes}m ago"
        else -> "${elapsed.inWholeHours}h ago"
    }
}
