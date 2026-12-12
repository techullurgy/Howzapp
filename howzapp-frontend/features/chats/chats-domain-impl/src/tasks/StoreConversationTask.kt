package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.memberIds
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase

/**
 * Stores a conversation from the server after its people: a direct chat's peer (best effort) or every member of a
 * group, whose member table references the users table (so a group is only stored when all of them could be).
 */
class StoreConversationTask(
    private val conversationRepository: ConversationRepository,
    private val resolveUsers: ResolveUsersUseCase,
) {
    /** [conversation] once its people are stored, or null when a group member could not be (nothing stored then). */
    suspend fun withMembersStored(conversation: Conversation): Conversation? {
        val members = conversation.memberIds
        val stored = resolveUsers(members).mapTo(HashSet()) { it.userId }
        return conversation.takeIf { it !is Conversation.Group || stored.containsAll(members) }
    }

    /** Stores [conversation] (its people first); false when a group member could not be stored. */
    suspend fun store(conversation: Conversation): Boolean {
        val ready = withMembersStored(conversation) ?: return false
        conversationRepository.saveConversation(ready)
        return true
    }

    /** Fetches [conversationId] from the server and stores it. */
    suspend fun refresh(conversationId: String): Boolean {
        val conversation = conversationRepository.fetchConversationFromServer(conversationId).getOrNull() ?: return false
        return store(conversation)
    }
}
