package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.theme.icons.pause
import com.techullurgy.howzapp.core.presentation.theme.icons.play
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common.formatDuration
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionDescription
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.actionIcon
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.needsAction
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.progressText
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.ChatPreview
import com.techullurgy.howzapp.feature.chats.presentation.impl.preview.PreviewBubble

/** Music/audio file; plays through the conversation's audio coordinator like a voice note. */
@Composable
internal fun AudioMessageUiItem(
    item: AudioMessage,
    owner: OwnerMetadata,
    isPlaying: Boolean,
    elapsedMs: Long,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    /** The audio's download state; null (or downloaded) means it can be played. */
    downloadStatus: MediaDownloadStatus? = null,
) {
    val needsDownload = downloadStatus?.needsAction == true
    FileRow(
        icon = if (needsDownload) downloadStatus.actionIcon() ?: play else if (isPlaying) pause else play,
        iconDescription = if (needsDownload) downloadStatus.actionDescription() else if (isPlaying) "Pause" else "Play",
        onIconClick = onTogglePlay,
        title = item.title ?: "Audio",
        subtitle = listOfNotNull(
            item.artist,
            downloadStatus?.progressText() ?: if (isPlaying || elapsedMs > 0) {
                "${formatDuration(elapsedMs)} / ${formatDuration(item.durationSeconds * 1000L)}"
            } else {
                formatDuration(item.durationSeconds * 1000L)
            }
        ).joinToString(" · "),
        owner = owner,
        modifier = modifier
    )
}

private data class AudioPreviewState(
    val status: MediaDownloadStatus? = null,
    val isPlaying: Boolean = false,
    val elapsedMs: Long = 0,
    val title: String? = "Evening Drive",
    val artist: String? = "The Band",
)

private class AudioPreviewProvider : PreviewParameterProvider<AudioPreviewState> {
    override val values = sequenceOf(
        AudioPreviewState(),
        AudioPreviewState(isPlaying = true, elapsedMs = 61_000),
        AudioPreviewState(title = null, artist = null),
        AudioPreviewState(status = MediaDownloadStatus.NotDownloaded),
        AudioPreviewState(status = MediaDownloadStatus.Downloading(0.3f)),
        AudioPreviewState(status = MediaDownloadStatus.Failed(null)),
    )
}

@Preview
@Composable
private fun AudioMessageUiItemPreview(@PreviewParameter(AudioPreviewProvider::class) state: AudioPreviewState) {
    AppPreview {
        PreviewBubble(ChatPreview.other()) {
            AudioMessageUiItem(
                item = AudioMessage(ChatPreview.media("audio_1", "audio/mpeg", 5_000_000), state.title, state.artist, 215),
                owner = ChatPreview.other(),
                isPlaying = state.isPlaying,
                elapsedMs = state.elapsedMs,
                onTogglePlay = {},
                downloadStatus = state.status
            )
        }
    }
}
