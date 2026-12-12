package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionError
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageActionException
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAction
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageActionKind
import com.techullurgy.howzapp.feature.chats.domain.api.observers.PendingMessageActionsUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.MessageActionsRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Sends queued personal changes (stars, votes, delete for me), oldest first, while connected. A sent one leaves the
 * queue; one the server refused for good (not allowed, closed poll, …) leaves it too and the stored message is
 * fetched again, which undoes what was shown. A lost connection leaves the rest for the next time it is up.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
internal class DefaultPendingMessageActionsUpstreamObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val messageActions: MessageActionsRepository,
    @Provided private val chatSyncManager: ChatSyncManager,
) : PendingMessageActionsUpstreamObserver {

    private var job: Job? = null

    override fun observe() {
        if (job?.isActive == true) return
        job = chatSyncManager.connectionState
            .flatMapLatest { if (it == AppConnectionState.Connected) conversationRepository.observePendingMessageActions() else emptyFlow() }
            .onEach { pending -> sendAll(pending) }
            .launchIn(scope)
    }

    /** Sends in order and stops at the first failure that may pass (offline, server trouble). */
    internal suspend fun sendAll(pending: List<PendingMessageAction>) {
        for (action in pending) {
            val result = send(action)
            val error = (result.exceptionOrNull() as? MessageActionException)?.error
            when {
                result.isSuccess -> conversationRepository.completePendingMessageAction(action)
                error == MessageActionError.NotAllowed || error == MessageActionError.Rejected -> {
                    conversationRepository.completePendingMessageAction(action)
                    conversationRepository.refreshMessage(action.message.conversationId, action.message.seqNo)
                }
                else -> return
            }
        }
    }

    private suspend fun send(action: PendingMessageAction): Result<Unit> = when (action.kind) {
        PendingMessageActionKind.Star -> messageActions.star(action.message, starred = true)
        PendingMessageActionKind.Unstar -> messageActions.star(action.message, starred = false)
        PendingMessageActionKind.Vote -> messageActions.votePoll(action.message, action.optionIds)
        PendingMessageActionKind.Hide -> messageActions.deleteForMe(action.message)
    }
}
