@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.data.repos.impl

import androidx.paging.PagingSource
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversation
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.data.mappers.toOutboxMessage
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageOutboxDao
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationParticipantsCrossRef
import com.techullurgy.howzapp.feature.chats.db.models.GroupParticipantTypeStored
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupParticipantType
import com.techullurgy.howzapp.feature.chats.domain.api.models.OutboxMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

@Singleton
internal class ConversationLocalRepositoryImpl(
    @Provided private val conversationDao: ConversationDao,
    @Provided private val messageDao: ConversationMessageDao,
    @Provided private val outboxDao: ConversationMessageOutboxDao,
    @Provided private val database: Database,
) : ConversationLocalRepository {
    override suspend fun saveConversation(conversation: Conversation) {
        database.withWriteTransaction {
            val conversationEntity = ConversationEntity(conversation.conversationId)
            conversationDao.upsertConversation(conversationEntity)
            when (conversation) {
                is Conversation.Direct -> {
                    val directConversationEntity = DirectConversationEntity(
                        conversationId = conversation.conversationId,
                        to = conversation.to
                    )
                    conversationDao.upsertDirectConversation(directConversationEntity)
                }
                is Conversation.Group -> {
                    val groupConversationEntity = GroupConversationEntity(
                        conversationId = conversation.conversationId,
                        title = conversation.title,
                        avatarUrl = conversation.avatarUrl,
                        createdAt = conversation.createdAt
                    )
                    conversationDao.upsertGroupConversation(groupConversationEntity)

                    conversation.participants.forEach { participant ->
                        val crossRef = GroupConversationParticipantsCrossRef(
                            conversationId = conversation.conversationId,
                            userId = participant.userId,
                            joinedAt = participant.joinedAt,
                            type = when (participant.type) {
                                GroupParticipantType.ADMIN -> GroupParticipantTypeStored.ADMIN
                                GroupParticipantType.MEMBER -> GroupParticipantTypeStored.MEMBER
                            }
                        )
                        conversationDao.upsertGroupParticipants(crossRef)
                    }
                }
            }
        }
    }

    override suspend fun saveMessage(message: ConversationMessage) {
        messageDao.upsert(message.toConversationMessageEntity())
    }

    override suspend fun saveMessages(messages: List<ConversationMessage>) {
        messageDao.upsertAll(messages.map { it.toConversationMessageEntity() })
    }

    override fun observeForConversation(conversationId: String): Flow<Conversation?> {
        return conversationDao.observeConversation(conversationId)
            .map { it?.toConversation() }
            .distinctUntilChanged()
    }

    override fun observeForOutboxMessagesInComplete(conversationId: String): Flow<List<OutboxMessage>> {
        return outboxDao.observeOutboxMessagesInComplete(conversationId).map {
            it.map { out -> out.toOutboxMessage() }
        }.distinctUntilChanged()
    }

    override fun observeUnreadMessagesCount(conversationId: String): Flow<Int> {
        return messageDao.observeUnreadCount(conversationId).distinctUntilChanged()
    }

    override fun pagingSource(conversationId: String): PagingSource<Int, ConversationMessageEntity> {
        return messageDao.pagingSource(conversationId)
    }

    override suspend fun hasMessages(conversationId: String): Boolean {
        return messageDao.hasMessages(conversationId)
    }

    override suspend fun getFirstUnreadOffset(conversationId: String): Int? {
        return messageDao.getFirstUnreadOffset(conversationId)
    }

    override suspend fun getMessageOffset(conversationId: String, messageId: String): Int? {
        return messageDao.getMessageOffset(conversationId, messageId)
    }

    override suspend fun getOldestTimestamp(conversationId: String): Long? {
        return messageDao.getOldestTimestamp(conversationId)
    }

    override suspend fun deleteFailedOutboxEntry(outboxId: String): Boolean {
        return outboxDao.deleteFailedOrCancelled(outboxId) > 0
    }

    override suspend fun retryFailedOutboxEntry(outboxId: String): Boolean {
        return outboxDao.resetFailedOrCancelledToPending(outboxId, Clock.System.now()) > 0
    }
}
