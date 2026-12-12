package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.input

import androidx.compose.foundation.layout.size

/** Averages [this] down to at most [max] values. */
internal fun List<Int>.downsample(max: Int): List<Int> {
    if (size <= max) return this
    val bucket = size.toDouble() / max
    return List(max) { i ->
        val from = (i * bucket).toInt()
        val to = ((i + 1) * bucket).toInt().coerceAtMost(size).coerceAtLeast(from + 1)
        subList(from, to).average().toInt()
    }
}
