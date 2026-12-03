package com.techullurgy.howzapp.feature.chats.domain.impl.tasks

import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

class ConversationsSyncWithServerTask(
    private val conversationRepository: ConversationRepository,
    private val saveMessagesToLocalDatabaseTask: SaveMessagesToLocalDatabaseTask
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
     * Messages are stored under their conversation, so a conversation this device does not know
     * yet is skipped. Nothing is lost: the next sync starts from the same last seqNo.
     */
    private suspend fun syncConversation(conversationId: String) {
        val conversation = conversationRepository.findConversation(conversationId) ?: return
        val lastMessageSeqNo = conversationRepository.obtainLastMessageSeqNo(conversationId) ?: -1L
        conversationRepository.syncConversationFromServer(conversationId, lastMessageSeqNo)
            .onSuccess { messages ->
                if (messages.isNotEmpty()) saveMessagesToLocalDatabaseTask(conversation, messages)
            }
    }
}