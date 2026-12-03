@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.core.utils.bufferUniqueSequential
import com.techullurgy.howzapp.feature.chats.domain.api.observers.PendingMessageReactionsUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Sends queued reaction changes one by one, oldest first, while connected; each is marked done
 * once the server accepted it. A failed one is tried again when the connection comes back.
 */
@Singleton
internal class DefaultPendingMessageReactionsUpstreamObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val chatSyncManager: ChatSyncManager
) : PendingMessageReactionsUpstreamObserver {

    private val observationFlow = conversationRepository.findIncompletedPendingMessageReactions()
        .bufferUniqueSequential { it.id }
        .onEach { reaction ->
            conversationRepository.sendPendingMessageReaction(reaction)
                .onSuccess { conversationRepository.markPendingMessageReactionAsComplete(reaction.id) }
        }

    override fun observe() {
        chatSyncManager.connectionState
            .flatMapLatest {
                if (it == AppConnectionState.Connected) observationFlow else emptyFlow()
            }
            .launchIn(scope)
    }
}
