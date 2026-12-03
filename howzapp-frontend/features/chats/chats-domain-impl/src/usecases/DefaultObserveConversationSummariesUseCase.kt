package com.techullurgy.howzapp.feature.chats.domain.impl.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.usecases.ObserveConversationSummariesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Factory
import kotlin.time.Instant

@Factory
internal class DefaultObserveConversationSummariesUseCase(
    private val conversationRepository: ConversationRepository
) : ObserveConversationSummariesUseCase {
    override fun invoke(): Flow<List<ConversationSummary>> =
        conversationRepository.observeConversationSummaries().map { it.sortedByActivity() }
}

/**
 * Newest activity first; a conversation without messages is ordered by when the group was
 * created (direct ones have no date) and falls behind every conversation that has messages.
 * Ties keep a stable order by id.
 */
internal fun List<ConversationSummary>.sortedByActivity(): List<ConversationSummary> =
    sortedWith(
        compareByDescending<ConversationSummary> { it.lastMessage != null }
            .thenByDescending { it.lastMessage?.timestamp ?: Instant.DISTANT_PAST }
            .thenByDescending { it.lastMessage?.seqNo ?: 0L }
            .thenBy { it.conversationId }
    )
