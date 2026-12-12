package com.techullurgy.howzapp.feature.chats.domain.impl.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media

/** Where a received media is stored, relative to the app's media directory. */
internal object MediaFiles {
    fun relativePath(conversationId: String, media: Media): String =
        "${safe(conversationId)}/${safe(media.id.id)}.${extension(media)}"

    private fun safe(part: String): String = part.map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }.joinToString("")

    private fun extension(media: Media): String =
        EXTENSIONS[media.mimeType.lowercase().substringBefore(';').trim()]
            ?: media.url.substringBefore('?').substringBefore('#').substringAfterLast('/', "")
                .substringAfterLast('.', "").lowercase()
                .takeIf { it.length in 1..5 && it.all(Char::isLetterOrDigit) }
            ?: "bin"

    private val EXTENSIONS = mapOf(
        "image/jpeg" to "jpg",
        "image/jpg" to "jpg",
        "image/png" to "png",
        "image/gif" to "gif",
        "image/webp" to "webp",
        "image/heic" to "heic",
        "video/mp4" to "mp4",
        "video/quicktime" to "mov",
        "video/3gpp" to "3gp",
        "video/webm" to "webm",
        "audio/mpeg" to "mp3",
        "audio/mp4" to "m4a",
        "audio/aac" to "aac",
        "audio/ogg" to "ogg",
        "audio/wav" to "wav",
        "application/pdf" to "pdf",
    )
}
