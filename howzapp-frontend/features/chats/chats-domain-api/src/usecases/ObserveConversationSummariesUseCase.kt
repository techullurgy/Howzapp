package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationSummary
import kotlinx.coroutines.flow.Flow

/** The conversations list, most recently active first. Re-emits on every relevant change. */
interface ObserveConversationSummariesUseCase {
    operator fun invoke(): Flow<List<ConversationSummary>>
}
