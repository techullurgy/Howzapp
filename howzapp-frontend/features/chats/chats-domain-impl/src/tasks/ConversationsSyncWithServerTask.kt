package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.changesConversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.referencedUserIds
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

/**
 * Brings every conversation the server lists up to date: new messages, and the conversation itself when this device
 * does not know it yet or a group event (members, admins, name, icon) arrived. The users a conversation or its messages
 * name are fetched first, so screens can show their names.
 */
class ConversationsSyncWithServerTask(
    private val conversationRepository: ConversationRepository,
    private val saveMessagesToLocalDatabaseTask: SaveMessagesToLocalDatabaseTask,
    private val resolveUsers: ResolveUsersUseCase,
) {
    suspend operator fun invoke() {
        conversationRepository.syncHandshake()
            .onSuccess { conversationIds ->
                supervisorScope {
                    val deferreds = conversationIds.map { conversationId ->
                        async { syncConversation(conversationId) }
                    }

                    deferreds.awaitAll()
                }
            }
    }

    /**
     * Nothing is stored when a step fails, so the next sync starts again from the same last seqNo.
     */
    private suspend fun syncConversation(conversationId: String) {
        val known = conversationRepository.findConversation(conversationId)
        val lastMessageSeqNo = conversationRepository.obtainLastMessageSeqNo(conversationId) ?: -1L
        val messages = conversationRepository.syncConversationFromServer(conversationId, lastMessageSeqNo)
            .getOrElse { return }

        val conversation = when {
            known == null -> fetchWithMembers(conversationId) ?: return
            messages.any { it.changesConversation } -> fetchWithMembers(conversationId) ?: known
            else -> known
        }
        if (known != null && messages.isEmpty() && conversation == known) return

        // Best effort: a name that can't be fetched now shows up once a later lookup stores it.
        resolveUsers(messages.flatMap { it.referencedUserIds() }.distinct())
        saveMessagesToLocalDatabaseTask(conversation, messages)
    }

    /**
     * The server's details of [conversationId] once its members are stored. A group keeps a reference to each member's
     * user row, so it is only returned when every member could be stored.
     */
    private suspend fun fetchWithMembers(conversationId: String): Conversation? {
        val conversation = conversationRepository.fetchConversationFromServer(conversationId).getOrNull() ?: return null
        return StoreConversationTask(conversationRepository, resolveUsers).withMembersStored(conversation)
    }
}
