package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages

import com.techullurgy.howzapp.feature.chats.domain.api.models.content.AudioMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.CallMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ContactMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.DocumentMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.GifMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.ImageMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.LocationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.StickerMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.SystemMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.TextMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VideoMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.VoiceMessage
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.messages.item.AnchorDirection
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.ListItem
import com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model.OwnerMetadata

internal fun decideAnchorDirection(
    previous: ListItem?,
    current: ListItem
): AnchorDirection? {
    val isAnchorEnabled = previous.let { prev ->
        current.let { curr ->
            when {
                curr is ListItem.MessageListItem -> {
                    if(curr.message.owner is OwnerMetadata.Person) {
                        when {
                            prev !is ListItem.MessageListItem -> true
                            prev.message.owner !is OwnerMetadata.Person -> true
                            else -> {
                                val prevOwnerClass = prev.message.owner::class
                                val currOwnerClass = curr.message.owner::class

                                prevOwnerClass != currOwnerClass
                            }
                        }
                    } else false
                }
                else -> false
            }
        }
    }

    return if(isAnchorEnabled) {
        val owner = (current as ListItem.MessageListItem).message.owner
        when(owner) {
            is OwnerMetadata.Person.Other -> AnchorDirection.LEFT
            is OwnerMetadata.Person.You -> AnchorDirection.RIGHT
            else -> null
        }
    } else null
}

internal fun decideContentType(item: ListItem): LazyItemContentType {
    return when(item) {
        is ListItem.MessageListItem -> {
            when(item.message.content) {
                is ImageMessage -> LazyItemContentType.MESSAGE_IMAGE
                is SystemMessage -> LazyItemContentType.MESSAGE_SYSTEM
                is TextMessage -> LazyItemContentType.MESSAGE_TEXT
                is VoiceMessage -> LazyItemContentType.MESSAGE_VOICE
                is VideoMessage, is GifMessage, is StickerMessage -> LazyItemContentType.MESSAGE_VISUAL_MEDIA
                is AudioMessage, is DocumentMessage -> LazyItemContentType.MESSAGE_FILE
                is CallMessage, is ContactMessage, is LocationMessage, is PollMessage ->
                    LazyItemContentType.MESSAGE_CARD
            }
        }
        is ListItem.Separator.Combined -> LazyItemContentType.SEPARATOR_COMBINED
        is ListItem.Separator.DateSeparator -> LazyItemContentType.SEPARATOR_DATE
        is ListItem.Separator.UnreadMessagesSeparator -> LazyItemContentType.SEPARATOR_UNREAD_MESSAGES
    }
}

internal enum class LazyItemContentType {
    SEPARATOR_COMBINED,
    SEPARATOR_DATE,
    SEPARATOR_UNREAD_MESSAGES,
    MESSAGE_SYSTEM,
    MESSAGE_TEXT,
    MESSAGE_IMAGE,
    MESSAGE_VOICE,
    MESSAGE_VISUAL_MEDIA,
    MESSAGE_FILE,
    MESSAGE_CARD,
}
