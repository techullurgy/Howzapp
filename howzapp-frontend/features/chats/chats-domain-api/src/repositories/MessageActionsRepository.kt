package com.techullurgy.howzapp.feature.chats.domain.api.repositories

import com.techullurgy.howzapp.feature.chats.domain.api.models.PollOptionEdit
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageRef

/**
 * Changes to sent messages, made on the server (not queued: they need the connection). Each one, once accepted,
 * fetches the message again and stores it. Failures are
 * [com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException]s.
 */
interface MessageActionsRepository {
    suspend fun edit(message: MessageRef, text: String): Result<Unit>
    suspend fun deleteForEveryone(message: MessageRef): Result<Unit>
    suspend fun star(message: MessageRef, starred: Boolean): Result<Unit>
    suspend fun votePoll(message: MessageRef, optionIds: List<String>): Result<Unit>

    /** Hides the message from you on every device (not refetched: it is removed locally). */
    suspend fun deleteForMe(message: MessageRef): Result<Unit>

    suspend fun closePoll(message: MessageRef): Result<Unit>
    suspend fun editPoll(message: MessageRef, question: String, options: List<PollOptionEdit>): Result<Unit>
}
