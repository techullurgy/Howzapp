package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A component's view of its media's download: the state and the action button's behaviour. */
@Immutable
internal class MediaDownloadBinding(
    val status: MediaDownloadStatus,
    val onAction: () -> Unit,
) {
    companion object {
        /** For components shown without a conversation (previews): nothing to download, show the media as is. */
        val None = MediaDownloadBinding(MediaDownloadStatus.Unsupported) {}
    }
}

/**
 * Creates the component's own [MediaDownloadViewModel], scoped to this composition.
 * Without a [conversationId] there is nothing to download and the media is shown from its url.
 * Goes through [LocalMediaDownloads], so a screen (or a test) can supply its own source.
 */
@Composable
internal fun rememberMediaDownload(conversationId: String?, media: Media): MediaDownloadBinding =
    LocalMediaDownloads.current(conversationId, media)

/** How components obtain their media's [MediaDownloadBinding]; by default a Koin-created ViewModel per component. */
internal val LocalMediaDownloads =
    compositionLocalOf<@Composable (conversationId: String?, media: Media) -> MediaDownloadBinding> {
        { conversationId, media -> rememberViewModelMediaDownload(conversationId, media) }
    }

@Composable
private fun rememberViewModelMediaDownload(conversationId: String?, media: Media): MediaDownloadBinding {
    if (conversationId == null) return MediaDownloadBinding.None

    val owner = rememberViewModelStoreOwner()
    val viewModel = koinViewModel<MediaDownloadViewModel>(
        viewModelStoreOwner = owner,
        parameters = { parametersOf(conversationId, media) }
    )
    val status by viewModel.status.collectAsStateWithLifecycle()
    return remember(status, viewModel) { MediaDownloadBinding(status, viewModel::onAction) }
}
