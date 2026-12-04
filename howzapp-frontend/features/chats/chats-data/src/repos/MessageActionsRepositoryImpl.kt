package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.common.requests.PollOptionEditDto
import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MessageActionsRepository
import kotlinx.io.IOException
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class MessageActionsRepositoryImpl(
    @Provided private val conversationApi: ConversationApi,
    @Provided private val conversationRepository: ConversationRepository,
) : MessageActionsRepository {

    override suspend fun edit(message: MessageRef, text: String): Result<Unit> =
        conversationApi.editMessage(message.conversationId, message.messageId, text).refreshed(message)

    override suspend fun deleteForEveryone(message: MessageRef): Result<Unit> =
        conversationApi.deleteMessage(message.conversationId, message.messageId).refreshed(message)

    override suspend fun star(message: MessageRef, starred: Boolean): Result<Unit> =
        conversationApi.starMessage(message.conversationId, message.messageId, starred).refreshed(message)

    override suspend fun votePoll(message: MessageRef, optionIds: List<String>): Result<Unit> =
        conversationApi.votePoll(message.conversationId, message.messageId, optionIds).refreshed(message)

    override suspend fun deleteForMe(message: MessageRef): Result<Unit> =
        conversationApi.deleteMessageForMe(message.conversationId, message.messageId).failureMapped()

    override suspend fun closePoll(message: MessageRef): Result<Unit> =
        conversationApi.closePoll(message.conversationId, message.messageId).refreshed(message)

    override suspend fun editPoll(message: MessageRef, question: String, options: List<PollOptionEdit>): Result<Unit> =
        conversationApi.editPoll(message.conversationId, message.messageId, question, options.map { PollOptionEditDto(it.id, it.title) })
            .refreshed(message)

    private fun Result<Unit>.failureMapped(): Result<Unit> =
        exceptionOrNull()?.let { Result.failure(it.toMessageActionException()) } ?: this

    /**
     * Once the server accepted the change, the stored copy is fetched again (best effort: the `chat.message_updated`
     * the server pushes refreshes it too).
     */
    private suspend fun Result<Unit>.refreshed(message: MessageRef): Result<Unit> {
        exceptionOrNull()?.let { return Result.failure(it.toMessageActionException()) }
        conversationRepository.refreshMessage(message.conversationId, message.seqNo)
        return Result.success(Unit)
    }
}

/** A network failure as a [MessageActionException]: unreachable, not allowed, refused or unknown. */
internal fun Throwable.toMessageActionException(): MessageActionException = when (this) {
    is MessageActionException -> this
    is HttpException -> MessageActionException(
        when (status) {
            403, 404, 422 -> MessageActionError.NotAllowed
            in 400..499 -> MessageActionError.Rejected
            else -> MessageActionError.Unknown
        },
        this
    )
    is IOException -> MessageActionException(MessageActionError.NoConnection, this)
    else -> MessageActionException(MessageActionError.Unknown, this)
}
