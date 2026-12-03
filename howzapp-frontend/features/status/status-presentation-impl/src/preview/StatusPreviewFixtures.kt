package com.techullurgy.howzapp.feature.status.presentation.impl.preview

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.presentation.impl.entrylist.StatusEntryUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusItemUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusUserUi
import com.techullurgy.howzapp.feature.status.presentation.impl.viewer.StatusViewerUi

/** Sample data shared by the `@Preview`s of the status components. Used by previews only. */
internal object StatusPreview {
    val alice = StatusUserUi("alice", "Alice", "https://example.com/alice.jpg", isOwn = false)
    val bobWithoutPicture = StatusUserUi("bob", "Bob", null, isOwn = false)
    val me = StatusUserUi("me", "You", null, isOwn = true)

    val media = StatusMedia("https://example.com/status.jpg", null, "image/jpeg", 1_200_000, 1080, 1920)
    val videoMedia = StatusMedia("https://example.com/status.mp4", null, "video/mp4", 8_000_000, 1080, 1920)

    const val shortText = "Good morning!"
    const val longText = "A much longer text status that fills the screen, so the wrapping, the padding " +
        "and the font size can be checked at a glance. It stays up for a few seconds longer."

    val text = StatusContent.Text(shortText, 0xFF1B5E20)
    val longTextContent = StatusContent.Text(longText, 0xFF4A148C)
    val image = StatusContent.Image(media, caption = null)
    val imageWithCaption = StatusContent.Image(media, caption = "Sunset at the beach 🌅")
    val video = StatusContent.Video(videoMedia, durationSeconds = 18, caption = null)
    val videoWithCaption = StatusContent.Video(videoMedia, durationSeconds = 18, caption = "Look at this")
    val audioMedia = StatusMedia("https://example.com/status.m4a", null, "audio/mp4", 240_000, null, null)
    val audio = StatusContent.Audio(audioMedia, durationSeconds = 14)

    fun item(content: StatusContent, postedText: String = "Today, 9:41 AM") =
        StatusItemUi(id = "status_1", content = content, durationMs = 10_000, postedText = postedText)

    val entryUnseen = StatusEntryUi("alice", "Alice", "https://example.com/alice.jpg", "5m ago", listOf(false))
    val entryPartlySeen = StatusEntryUi("carol", "Carol", null, "2h ago", listOf(true, true, false))
    val entrySeen = StatusEntryUi("bob", "Bob", null, "7h ago", listOf(true, true))
    val entryLongName = StatusEntryUi("dave", "Dave with a very long display name that has to be cut off", null, "23h ago", listOf(true))
    val entryMine = StatusEntryUi("me", "My status", null, "just now", listOf(false, false))

    val viewers = listOf(
        StatusViewerUi("v1", "Alice", "https://example.com/alice.jpg", "2 minutes ago"),
        StatusViewerUi("v2", "Bob", null, "1 hour ago"),
        StatusViewerUi("v3", "Charlie with a very long display name that gets cut off", null, "Yesterday"),
    )
}
