package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.PollOptionDto
import com.techullurgy.howzapp.common.dto.SystemEventDto
import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.server.conversation.domain.InvalidMessage
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.platform.domain.UserId

/**
 * Text, polls and system events map to domain content (the service has rules for them). Every other kind is checked
 * for shape here and kept as its API JSON (`MessageContent.Other`), returned unchanged.
 */
internal fun MessageContentDto.toDomain(): MessageContent = when (this) {
    is MessageContentDto.TextMessageDto -> MessageContent.Text(text)
    is MessageContentDto.PollMessageDto -> MessageContent.Poll(
        question = question,
        options = options.map { PollOption(it.id, it.title, it.voters.map(UserId::parse)) },
        multipleAnswers = multipleAnswers,
    )
    is MessageContentDto.SystemMessageDto -> MessageContent.System(event.toDomain())
    else -> {
        checkShape()
        MessageContent.Other(kind(), HttpJson.encodeToString(MessageContentDto.serializer(), this))
    }
}

internal fun MessageContent.toDto(): MessageContentDto = when (this) {
    is MessageContent.Text -> MessageContentDto.TextMessageDto(text)
    is MessageContent.Poll -> MessageContentDto.PollMessageDto(
        question = question,
        options = options.map { PollOptionDto(it.id, it.title, it.voters.map(UserId::value)) },
        multipleAnswers = multipleAnswers,
        closed = closed,
    )
    is MessageContent.System -> MessageContentDto.SystemMessageDto(event.toDto())
    is MessageContent.Other -> HttpJson.decodeFromString(MessageContentDto.serializer(), body)
}

/** `image`, `video`, `voice`… from the DTO's class name. */
private fun MessageContentDto.kind(): String = this::class.simpleName.orEmpty().removeSuffix("MessageDto").lowercase()

private fun MessageContentDto.checkShape() {
    val problem = when (this) {
        is MessageContentDto.ImageMessageDto -> "An image message needs media".takeIf { medias.isEmpty() }
        is MessageContentDto.DocumentMessageDto -> "A document needs a file name".takeIf { fileName.isBlank() }
        is MessageContentDto.ContactMessageDto -> "A contact needs a phone number".takeIf { contact.phoneNumber.isBlank() }
        is MessageContentDto.LocationMessageDto -> "Invalid coordinates".takeIf { latitude !in -90.0..90.0 || longitude !in -180.0..180.0 }
        is MessageContentDto.AudioMessageDto,
        is MessageContentDto.VideoMessageDto,
        is MessageContentDto.VoiceMessageDto,
        is MessageContentDto.CallMessageDto,
        -> "Duration must not be negative".takeIf { durationOf() < 0 }
        else -> null
    }
    if (problem != null) throw InvalidMessage(problem)
}

private fun MessageContentDto.durationOf(): Int = when (this) {
    is MessageContentDto.AudioMessageDto -> durationSeconds
    is MessageContentDto.VideoMessageDto -> durationSeconds
    is MessageContentDto.VoiceMessageDto -> durationSeconds
    is MessageContentDto.CallMessageDto -> durationSeconds
    else -> 0
}

private fun SystemEventDto.toDomain(): SystemEvent = when (this) {
    is SystemEventDto.UserJoinedDto -> SystemEvent.UserJoined(UserId.parse(userId))
    is SystemEventDto.UserLeftDto -> SystemEvent.UserLeft(UserId.parse(userId))
    is SystemEventDto.GroupNameChangedDto -> SystemEvent.GroupNameChanged(oldName, newName)
    is SystemEventDto.GroupIconChangedDto -> SystemEvent.GroupIconChanged(iconUrl)
    is SystemEventDto.AdminPromotedDto -> SystemEvent.AdminPromoted(UserId.parse(userId))
    is SystemEventDto.AdminRemovedDto -> SystemEvent.AdminRemoved(UserId.parse(userId))
}

private fun SystemEvent.toDto(): SystemEventDto = when (this) {
    is SystemEvent.UserJoined -> SystemEventDto.UserJoinedDto(userId.value)
    is SystemEvent.UserLeft -> SystemEventDto.UserLeftDto(userId.value)
    is SystemEvent.GroupNameChanged -> SystemEventDto.GroupNameChangedDto(oldName, newName)
    is SystemEvent.GroupIconChanged -> SystemEventDto.GroupIconChangedDto(iconUrl)
    is SystemEvent.AdminPromoted -> SystemEventDto.AdminPromotedDto(userId.value)
    is SystemEvent.AdminRemoved -> SystemEventDto.AdminRemovedDto(userId.value)
}
