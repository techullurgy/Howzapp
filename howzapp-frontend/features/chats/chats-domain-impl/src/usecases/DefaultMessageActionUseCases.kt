package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import kotlin.time.Clock
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObtainOwnerUserUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.FindMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditPollUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesForMeUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ClosePollUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.models.content.PollMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollLimits
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MessageActionsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.DeleteMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.EditMessageUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveStarredMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.StarMessagesUseCase
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.VotePollUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

private fun Result<Unit>.toActionResult(): MessageActionResult = fold(
    onSuccess = { MessageActionResult.Done },
    onFailure = { MessageActionResult.Failed((it as? MessageActionException)?.error ?: MessageActionError.Unknown) }
)

/** Runs [action] for each of [messages] in order and stops at the first failure. */
private suspend fun eachUntilFailure(messages: List<MessageRef>, action: suspend (MessageRef) -> Result<Unit>): MessageActionResult {
    for (message in messages.distinct()) {
        val result = action(message).toActionResult()
        if (result is MessageActionResult.Failed) return result
    }
    return MessageActionResult.Done
}

@Factory
internal class DefaultEditMessageUseCase(
    @Provided private val messageActions: MessageActionsRepository,
) : EditMessageUseCase {
    override suspend fun invoke(message: MessageRef, text: String): MessageActionResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return MessageActionResult.Failed(MessageActionError.Rejected)
        return messageActions.edit(message, trimmed).toActionResult()
    }
}

@Factory
internal class DefaultDeleteMessagesUseCase(
    @Provided private val messageActions: MessageActionsRepository,
) : DeleteMessagesUseCase {
    override suspend fun invoke(messages: List<MessageRef>): MessageActionResult =
        eachUntilFailure(messages) { messageActions.deleteForEveryone(it) }
}

@Factory
internal class DefaultStarMessagesUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    private val clock: Clock = Clock.System,
) : StarMessagesUseCase {
    override suspend fun invoke(messages: List<MessageRef>, starred: Boolean): MessageActionResult {
        val kind = if (starred) PendingMessageActionKind.Star else PendingMessageActionKind.Unstar
        messages.distinct().forEach { message ->
            conversationRepository.setMessageStarred(message.conversationId, message.messageId, starred)
            conversationRepository.savePendingMessageAction(PendingMessageAction(message, kind, createdAt = clock.now()))
        }
        return MessageActionResult.Done
    }
}

@Factory
internal class DefaultVotePollUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val obtainOwnerUserUseCase: ObtainOwnerUserUseCase,
    private val clock: Clock = Clock.System,
) : VotePollUseCase {
    override suspend fun invoke(message: MessageRef, optionIds: List<String>): MessageActionResult {
        val me = obtainOwnerUserUseCase()?.userId ?: return MessageActionResult.Failed(MessageActionError.Unknown)
        val stored = conversationRepository.findMessageInConversation(message.conversationId, message.messageId)
            ?: return MessageActionResult.Failed(MessageActionError.NotAllowed)
        val poll = stored.content as? PollMessage ?: return MessageActionResult.Failed(MessageActionError.NotAllowed)
        if (stored.deleted || poll.closed) return MessageActionResult.Failed(MessageActionError.NotAllowed)
        val chosen = optionIds.distinct().filter { id -> poll.options.any { it.id == id } }
        if (!poll.multipleAnswers && chosen.size > 1) return MessageActionResult.Failed(MessageActionError.Rejected)

        // Shown at once; the queue sends it and the server's copy replaces this one.
        val voted = poll.copy(options = poll.options.map { option ->
            val others = option.voters - me
            option.copy(voters = if (option.id in chosen) others + me else others)
        })
        conversationRepository.saveMessages(listOf(stored.copy(content = voted)))
        conversationRepository.savePendingMessageAction(
            PendingMessageAction(message, PendingMessageActionKind.Vote, optionIds = chosen, createdAt = clock.now())
        )
        return MessageActionResult.Done
    }
}

@Factory
internal class DefaultDeleteMessagesForMeUseCase(
    @Provided private val conversationRepository: ConversationRepository,
    private val clock: Clock = Clock.System,
) : DeleteMessagesForMeUseCase {
    override suspend fun invoke(messages: List<MessageRef>) {
        messages.distinct().groupBy { it.conversationId }.forEach { (conversationId, refs) ->
            conversationRepository.removeMessagesLocally(conversationId, refs.map { it.messageId })
            refs.forEach { conversationRepository.savePendingMessageAction(PendingMessageAction(it, PendingMessageActionKind.Hide, createdAt = clock.now())) }
        }
    }
}

@Factory
internal class DefaultClosePollUseCase(
    @Provided private val messageActions: MessageActionsRepository,
) : ClosePollUseCase {
    override suspend fun invoke(message: MessageRef): MessageActionResult = messageActions.closePoll(message).toActionResult()
}

@Factory
internal class DefaultEditPollUseCase(
    @Provided private val messageActions: MessageActionsRepository,
) : EditPollUseCase {
    override suspend fun invoke(message: MessageRef, question: String, options: List<PollOptionEdit>): MessageActionResult {
        val title = question.trim()
        val edits = options.map { it.copy(title = it.title.trim()) }.filter { it.title.isNotEmpty() }
        val valid = title.isNotEmpty() && title.length <= PollLimits.MAX_QUESTION_LENGTH &&
            edits.size in PollLimits.MIN_OPTIONS..PollLimits.MAX_OPTIONS &&
            edits.map { it.title }.distinct().size == edits.size && edits.all { it.title.length <= PollLimits.MAX_OPTION_LENGTH }
        if (!valid) return MessageActionResult.Failed(MessageActionError.Rejected)
        return messageActions.editPoll(message, title, edits).toActionResult()
    }
}

@Factory
internal class DefaultFindMessageUseCase(
    @Provided private val conversationRepository: ConversationRepository,
) : FindMessageUseCase {
    override suspend fun invoke(conversationId: String, messageId: String): ConversationMessage? =
        conversationRepository.findMessageInConversation(conversationId, messageId)
}

@Factory
internal class DefaultObserveStarredMessagesUseCase(
    @Provided private val conversationRepository: ConversationRepository,
) : ObserveStarredMessagesUseCase {
    override fun invoke(conversationId: String): Flow<List<ConversationMessage>> =
        conversationRepository.observeStarredMessages(conversationId)
}
