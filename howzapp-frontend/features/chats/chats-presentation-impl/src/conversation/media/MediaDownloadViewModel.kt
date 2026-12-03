package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.CancelMediaDownloadUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DownloadMediaUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveMediaDownloadUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * The download state of one media item, for the one component that shows it (an image tile, a
 * voice note, a video, a document). It lives as long as that component is in composition; the
 * download itself continues without it, and the state comes back from the database.
 */
@KoinViewModel
internal class MediaDownloadViewModel(
    @Provided observeMediaDownloadUseCase: ObserveMediaDownloadUseCase,
    @Provided private val downloadMediaUseCase: DownloadMediaUseCase,
    @Provided private val cancelMediaDownloadUseCase: CancelMediaDownloadUseCase,
    @InjectedParam private val conversationId: String,
    @InjectedParam private val media: Media,
) : ViewModel() {

    val status: StateFlow<MediaDownloadStatus> = observeMediaDownloadUseCase(media.id.id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MediaDownloadStatus.NotDownloaded)

    /** Starts the download, or retries a failed one. */
    fun download() {
        viewModelScope.launch { downloadMediaUseCase(conversationId, media) }
    }

    /** Stops a running download. */
    fun cancel() {
        viewModelScope.launch { cancelMediaDownloadUseCase(media.id.id) }
    }

    /** What tapping the media's action button does in the current state. */
    fun onAction() {
        when (status.value) {
            MediaDownloadStatus.NotDownloaded, is MediaDownloadStatus.Failed -> download()
            MediaDownloadStatus.Queued, is MediaDownloadStatus.Downloading -> cancel()
            is MediaDownloadStatus.Downloaded, MediaDownloadStatus.Unsupported -> Unit
        }
    }
}
