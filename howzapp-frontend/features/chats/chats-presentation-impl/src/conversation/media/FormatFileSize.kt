package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media




internal fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "${(bytes / 104_857.6).toLong() / 10.0} MB"
    bytes >= 1_024 -> "${bytes / 1_024} KB"
    else -> "$bytes B"
}
