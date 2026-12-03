package com.techullurgy.howzapp.feature.chats.db.relations

import androidx.room3.Relation
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity

/** One row of the conversations list: the conversation, its newest message and its unread count. */
data class ConversationSummaryRelation(
    val conversationId: String,
    val lastMessageId: String?,
    val unreadCount: Int,

    @Relation(
        parentColumns = ["conversationId"],
        entityColumns = ["id"],
        entity = ConversationEntity::class
    )
    val conversation: ConversationRelation,

    @Relation(
        parentColumns = ["lastMessageId"],
        entityColumns = ["id"],
        entity = ConversationMessageEntity::class
    )
    val lastMessage: ConversationMessageEntity?
)
