package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import DefaultMediaPlayerWrapper
import MediaPlayerWrapper
import MediaRequest
import PlayerConfig
import VideoScalingMode
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import mediaPlatformContext

/**
 * What a video is played from: the file on the device when it is downloaded, otherwise its url.
 * Downloading is optional, so every state other than `Downloaded` streams.
 */
internal fun resolveVideoSource(media: Media, status: MediaDownloadStatus): MediaRequest =
    if (status is MediaDownloadStatus.Downloaded) {
        MediaRequest.Local(status.localPath)
    } else {
        MediaRequest.Video(media.url)
    }

internal val MediaRequest.isOnDevice: Boolean get() = this is MediaRequest.Local

internal fun createVideoPlayer(): MediaPlayerWrapper =
    DefaultMediaPlayerWrapper(
        context = mediaPlatformContext(),
        config = PlayerConfig(videoScalingMode = VideoScalingMode.FIT, keepScreenOrCpuAwake = true)
    )
