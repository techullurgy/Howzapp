package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CancelMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Scriptable download states and a record of what the components asked for. */
class FakeMediaDownloads {
    private val statuses = mutableMapOf<String, MutableStateFlow<MediaDownloadStatus>>()
    val downloads = mutableListOf<String>()
    val cancels = mutableListOf<String>()

    fun status(mediaId: String) = statuses.getOrPut(mediaId) { MutableStateFlow(MediaDownloadStatus.Unsupported) }

    fun set(mediaId: String, status: MediaDownloadStatus) {
        status(mediaId).value = status
    }

    val observe = object : ObserveMediaDownloadUseCase {
        override fun invoke(mediaId: String): Flow<MediaDownloadStatus> = status(mediaId)
    }
    val download = object : DownloadMediaUseCase {
        override suspend fun invoke(conversationId: String, media: Media): Boolean {
            downloads += media.id.id
            return true
        }
    }
    val cancel = object : CancelMediaDownloadUseCase {
        override suspend fun invoke(mediaId: String) {
            cancels += mediaId
        }
    }
}

/**
 * Supplies each component its own real [MediaDownloadViewModel] (built directly, no Koin) over the
 * fake downloads, the way the screen supplies one per component.
 */
@Composable
fun WithMediaDownloads(downloads: FakeMediaDownloads, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalMediaDownloads provides { conversationId, media ->
            if (conversationId == null) {
                MediaDownloadBinding.None
            } else {
                val viewModel = remember(media.id) {
                    MediaDownloadViewModel(downloads.observe, downloads.download, downloads.cancel, conversationId, media)
                }
                val status by viewModel.status.collectAsState()
                MediaDownloadBinding(status, viewModel::onAction)
            }
        },
        content = content
    )
}
