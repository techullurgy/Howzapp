package com.techullurgy.howzapp.server.conversation.data.r2dbc

import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.model.SystemEvent
import com.techullurgy.howzapp.server.platform.domain.UserId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** How message content is kept in the `messages.content` column (this module's own format, not the API's). */
@Serializable
internal sealed interface StoredContent {
    @Serializable @SerialName("text")
    data class Text(val text: String) : StoredContent

    @Serializable @SerialName("poll")
    data class Poll(val question: String, val options: List<StoredOption>, val multipleAnswers: Boolean, val closed: Boolean = false) : StoredContent

    @Serializable @SerialName("system")
    data class System(val event: Event) : StoredContent

    @Serializable @SerialName("other")
    data class Other(val kind: String, val body: String) : StoredContent

    @Serializable
    sealed interface Event {
        @Serializable @SerialName("joined") data class Joined(val userId: String) : Event
        @Serializable @SerialName("left") data class Left(val userId: String) : Event
        @Serializable @SerialName("renamed") data class Renamed(val oldName: String, val newName: String) : Event
        @Serializable @SerialName("icon") data class Icon(val url: String) : Event
        @Serializable @SerialName("promoted") data class Promoted(val userId: String) : Event
        @Serializable @SerialName("demoted") data class Demoted(val userId: String) : Event
    }
}

@Serializable
internal data class StoredOption(val id: String, val title: String, val voters: List<String>)

private val json = Json { ignoreUnknownKeys = true }

internal fun MessageContent.kind(): String = when (this) {
    is MessageContent.Text -> "text"
    is MessageContent.Poll -> "poll"
    is MessageContent.System -> "system"
    is MessageContent.Other -> kind
}

internal fun MessageContent.encode(): String = json.encodeToString(StoredContent.serializer(), toStored())

internal fun decodeContent(text: String): MessageContent = json.decodeFromString(StoredContent.serializer(), text).toDomain()

private fun MessageContent.toStored(): StoredContent = when (this) {
    is MessageContent.Text -> StoredContent.Text(text)
    is MessageContent.Poll -> StoredContent.Poll(question, options.map { StoredOption(it.id, it.title, it.voters.map(UserId::value)) }, multipleAnswers, closed)
    is MessageContent.System -> StoredContent.System(
        when (val e = event) {
            is SystemEvent.UserJoined -> StoredContent.Event.Joined(e.userId.value)
            is SystemEvent.UserLeft -> StoredContent.Event.Left(e.userId.value)
            is SystemEvent.GroupNameChanged -> StoredContent.Event.Renamed(e.oldName, e.newName)
            is SystemEvent.GroupIconChanged -> StoredContent.Event.Icon(e.iconUrl)
            is SystemEvent.AdminPromoted -> StoredContent.Event.Promoted(e.userId.value)
            is SystemEvent.AdminRemoved -> StoredContent.Event.Demoted(e.userId.value)
        },
    )
    is MessageContent.Other -> StoredContent.Other(kind, body)
}

private fun StoredContent.toDomain(): MessageContent = when (this) {
    is StoredContent.Text -> MessageContent.Text(text)
    is StoredContent.Poll -> MessageContent.Poll(question, options.map { PollOption(it.id, it.title, it.voters.map(::UserId)) }, multipleAnswers, closed)
    is StoredContent.System -> MessageContent.System(
        when (val e = event) {
            is StoredContent.Event.Joined -> SystemEvent.UserJoined(UserId(e.userId))
            is StoredContent.Event.Left -> SystemEvent.UserLeft(UserId(e.userId))
            is StoredContent.Event.Renamed -> SystemEvent.GroupNameChanged(e.oldName, e.newName)
            is StoredContent.Event.Icon -> SystemEvent.GroupIconChanged(e.url)
            is StoredContent.Event.Promoted -> SystemEvent.AdminPromoted(UserId(e.userId))
            is StoredContent.Event.Demoted -> SystemEvent.AdminRemoved(UserId(e.userId))
        },
    )
    is StoredContent.Other -> MessageContent.Other(kind, body)
}
