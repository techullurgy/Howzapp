package com.techullurgy.howzapp.feature.chats.presentation.impl

import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.FindMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditPollUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ClosePollUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesForMeUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveStarredMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.StarMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.VotePollUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records every message action and answers with [result]. */
internal class FakeMessageActions(var result: MessageActionResult = MessageActionResult.Done) {
    val calls = mutableListOf<String>()

    val edit = object : EditMessageUseCase {
        override suspend fun invoke(message: MessageRef, text: String) = result.also { calls += "edit ${message.messageId} $text" }
    }
    val delete = object : DeleteMessagesUseCase {
        override suspend fun invoke(messages: List<MessageRef>) = result.also { calls += "delete ${messages.joinToString { it.messageId }}" }
    }
    val star = object : StarMessagesUseCase {
        override suspend fun invoke(messages: List<MessageRef>, starred: Boolean) =
            result.also { calls += "${if (starred) "star" else "unstar"} ${messages.joinToString { it.messageId }}" }
    }
    val vote = object : VotePollUseCase {
        override suspend fun invoke(message: MessageRef, optionIds: List<String>) =
            result.also { calls += "vote ${message.messageId} ${optionIds.joinToString()}" }
    }

    val deleteForMe = object : DeleteMessagesForMeUseCase {
        override suspend fun invoke(messages: List<MessageRef>) { calls += "hide ${messages.joinToString { it.messageId }}" }
    }
    val closePoll = object : ClosePollUseCase {
        override suspend fun invoke(message: MessageRef) = result.also { calls += "close ${message.messageId}" }
    }
    val editPoll = object : EditPollUseCase {
        override suspend fun invoke(message: MessageRef, question: String, options: List<PollOptionEdit>) =
            result.also { calls += "editPoll ${message.messageId}@${message.seqNo} $question: ${options.joinToString { "${it.id}=${it.title}" }}" }
    }

    /** What [find] answers. */
    var stored: ConversationMessage? = null
    val find = object : FindMessageUseCase {
        override suspend fun invoke(conversationId: String, messageId: String) = stored
    }

    val starred = MutableStateFlow<List<ConversationMessage>>(emptyList())
    val observeStarred = object : ObserveStarredMessagesUseCase {
        override fun invoke(conversationId: String): Flow<List<ConversationMessage>> = starred
    }
}
