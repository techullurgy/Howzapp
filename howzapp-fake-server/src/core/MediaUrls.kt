package com.techullurgy.howzapp.fakeserver.core

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.SystemEventDto

/**
 * Media urls are stored relative (`/media/<name>`) and made absolute per request with [toPublic], so the same data
 * works for every host a client uses to reach the server (localhost, 10.0.2.2, a LAN address).
 */
class MediaUrls(private val baseUrl: String) {

    fun toPublic(url: String): String = if (url.startsWith("/")) baseUrl + url else url

    fun toPublicOrNull(url: String?): String? = url?.let { toPublic(it) }

    fun content(content: MessageContentDto): MessageContentDto = content.mapUrls(::toPublic)
    fun content(content: StatusContentDto): StatusContentDto = content.mapUrls(::toPublic)

    companion object {
        private const val MEDIA_SEGMENT = "/media/"

        /** Stored form of a url a client sent: our own media urls lose their host, foreign urls stay as they are. */
        fun toStored(url: String): String {
            val index = url.indexOf(MEDIA_SEGMENT)
            val absolute = url.startsWith("http://") || url.startsWith("https://")
            return if (absolute && index >= 0) url.substring(index) else url
        }

        fun toStoredOrNull(url: String?): String? = url?.let { toStored(it) }

        fun stored(content: MessageContentDto): MessageContentDto = content.mapUrls(::toStored)
        fun stored(content: StatusContentDto): StatusContentDto = content.mapUrls(::toStored)
    }
}

private fun MediaDto.mapUrls(map: (String) -> String): MediaDto =
    copy(url = map(url), thumbnailUrl = thumbnailUrl?.let(map))

fun MessageContentDto.mapUrls(map: (String) -> String): MessageContentDto = when (this) {
    is MessageContentDto.AudioMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.DocumentMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.GifMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.ImageMessageDto -> copy(medias = medias.map { it.mapUrls(map) })
    is MessageContentDto.StickerMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.VideoMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.VoiceMessageDto -> copy(media = media.mapUrls(map))
    is MessageContentDto.SystemMessageDto -> when (val event = event) {
        is SystemEventDto.GroupIconChangedDto -> copy(event = event.copy(iconUrl = map(event.iconUrl)))
        else -> this
    }
    is MessageContentDto.CallMessageDto,
    is MessageContentDto.ContactMessageDto,
    is MessageContentDto.LocationMessageDto,
    is MessageContentDto.PollMessageDto,
    is MessageContentDto.TextMessageDto -> this
}

fun StatusContentDto.mapUrls(map: (String) -> String): StatusContentDto = when (this) {
    is StatusContentDto.ImageStatusDto -> copy(media = media.mapUrls(map))
    is StatusContentDto.VideoStatusDto -> copy(media = media.mapUrls(map))
    is StatusContentDto.AudioStatusDto -> copy(media = media.mapUrls(map))
    is StatusContentDto.TextStatusDto -> this
}
