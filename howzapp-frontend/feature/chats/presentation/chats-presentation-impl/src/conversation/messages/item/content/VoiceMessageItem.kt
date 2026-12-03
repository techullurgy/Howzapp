package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media.rememberMediaDownload
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.rememberMessageItemViewModel
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.MessageUiItem
import org.koin.core.parameter.parametersOf

/**
 * Binds a voice message to its [VoiceMessageViewModel] (playback) and its media download. The button
 * downloads while the file is not on the device and plays it once it is.
 */
@Composable
internal fun VoiceMessageItem(
    message: MessageUiItem,
    content: VoiceMessage,
    modifier: Modifier = Modifier,
) {
    val download = rememberMediaDownload(message.conversationId, content.media)
    val viewModel = rememberMessageItemViewModel<VoiceMessageViewModel>(message.id) { parametersOf(message.id) }
    val playback = viewModel?.state?.collectAsStateWithLifecycle()?.value ?: AudioPlaybackUiState()

    VoiceMessageUiItem(
        item = content,
        owner = message.owner,
        isPlaying = playback.isPlaying,
        elapsedMs = playback.elapsedMs,
        onTogglePlay = {
            val localPath = (download.status as? MediaDownloadStatus.Downloaded)?.localPath
            if (localPath != null) viewModel?.onEvent(VoiceMessageEvent.TogglePlayback(localPath)) else download.onAction()
        },
        downloadStatus = download.status,
        modifier = modifier
    )
}
