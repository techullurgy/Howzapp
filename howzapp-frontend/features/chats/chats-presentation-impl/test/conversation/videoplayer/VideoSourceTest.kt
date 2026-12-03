package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.videoplayer

import MediaRequest
import com.techullurgy.howzapp.feature.chats.domain.api.models.MediaDownloadStatus
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MediaId
import kotlin.test.Test
import kotlin.test.assertEquals

class VideoSourceTest {
    private val media = Media(MediaId("m1"), "https://cdn/v.mp4", null, "video/mp4", 1, null, null)

    @Test
    fun `when the video is downloaded then it plays from the file`() {
        assertEquals(MediaRequest.Local("/media/c1/m1.mp4"), resolveVideoSource(media, MediaDownloadStatus.Downloaded("/media/c1/m1.mp4")))
    }

    @Test
    fun `when the video is in any other state then it streams from the url`() {
        listOf(
            MediaDownloadStatus.NotDownloaded,
            MediaDownloadStatus.Queued,
            MediaDownloadStatus.Downloading(0.5f),
            MediaDownloadStatus.Failed("x"),
            MediaDownloadStatus.Unsupported,
        ).forEach {
            assertEquals(MediaRequest.Video("https://cdn/v.mp4"), resolveVideoSource(media, it), "state $it")
        }
    }
}
