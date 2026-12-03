package com.techullurgy.howzapp.feature.chats.domain.impl.media

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.Media
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage

/**
 * The files of a message that are downloaded to the device: images, video, voice notes, audio and
 * documents. GIFs and stickers are small and rendered straight from their url.
 */
internal fun MessageContent.downloadableMedia(): List<Media> = when (this) {
    is ImageMessage -> medias
    is VideoMessage -> listOf(media)
    is VoiceMessage -> listOf(media)
    is AudioMessage -> listOf(media)
    is DocumentMessage -> listOf(media)
    else -> emptyList()
}
