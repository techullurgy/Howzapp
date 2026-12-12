package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.common

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallType
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.MessageContent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata

/** One-line summary of a message, for reply previews and the conversations list. */
internal fun MessageContent.previewText(nameOf: (String) -> String = { it }): String = when (this) {
    is TextMessage -> text
    is ImageMessage -> caption?.takeIf { it.isNotBlank() }
        ?: if (medias.size > 1) "${medias.size} photos" else "Photo"
    is VideoMessage -> caption?.takeIf { it.isNotBlank() } ?: "Video"
    is VoiceMessage -> "Voice message (${formatDuration(durationSeconds * 1000L)})"
    is AudioMessage -> title ?: "Audio"
    is DocumentMessage -> fileName
    is GifMessage -> "GIF"
    is StickerMessage -> "Sticker"
    is LocationMessage -> address ?: "Location"
    is ContactMessage -> "Contact: ${contact.name}"
    is PollMessage -> "Poll: $question"
    is CallMessage -> callType.label()
    is SystemMessage -> event.describe(nameOf)
}

internal fun OwnerMetadata.senderName(): String = when (this) {
    is OwnerMetadata.Person.You -> "You"
    is OwnerMetadata.Person.Other -> sender.name
    OwnerMetadata.System -> "System"
}

internal fun CallType.label(): String = when (this) {
    CallType.AUDIO -> "Voice call"
    CallType.VIDEO -> "Video call"
    CallType.MISSED_AUDIO -> "Missed voice call"
    CallType.MISSED_VIDEO -> "Missed video call"
}

/**
 * System events name users by id; [nameOf] resolves an id to a display name when one is known.
 */
internal fun SystemEvent.describe(nameOf: (String) -> String = { it }): String = when (this) {
    is SystemEvent.UserJoined -> "${nameOf(userId.id)} joined"
    is SystemEvent.UserLeft -> "${nameOf(userId.id)} left"
    is SystemEvent.AdminPromoted -> "${nameOf(userId.id)} is now an admin"
    is SystemEvent.AdminRemoved -> "${nameOf(userId.id)} is no longer an admin"
    is SystemEvent.GroupNameChanged -> "Group name changed from \"$oldName\" to \"$newName\""
    is SystemEvent.GroupIconChanged -> "Group icon changed"
}
