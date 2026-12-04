package com.techullurgy.howzapp.root.database

import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageActionDao
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageActionEntity
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import com.techullurgy.howzapp.feature.chats.db.converters.ConversationColumnTypeConverters
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageOutboxDao
import com.techullurgy.howzapp.feature.chats.db.dao.MessageUploadsDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageAcksDao
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageOutboxEntity
import com.techullurgy.howzapp.feature.chats.db.entities.DirectConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationEntity
import com.techullurgy.howzapp.feature.chats.db.entities.GroupConversationParticipantsCrossRef
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadDao
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadSettingsDao
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MediaDownloadSettingsEntity
import com.techullurgy.howzapp.feature.chats.db.entities.MessageUploadsEntity
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageAcksEntity
import com.techullurgy.howzapp.feature.chats.db.entities.PendingMessageReactionEntity
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageReactionDao
import com.techullurgy.howzapp.feature.status.db.converters.StatusColumnTypeConverters
import com.techullurgy.howzapp.feature.profile.db.dao.PrivacySettingsDao
import com.techullurgy.howzapp.feature.profile.db.entities.PrivacySettingsEntity
import com.techullurgy.howzapp.feature.status.db.dao.StatusDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusOutboxDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewReceiptDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewerDao
import com.techullurgy.howzapp.feature.status.db.entities.StatusEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusOutboxEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewReceiptEntity
import com.techullurgy.howzapp.feature.status.db.entities.StatusViewerEntity
import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.db.entities.UserEntity

@Database(
    version = 1,
    entities = [
        UserEntity::class,
        ConversationEntity::class,
        DirectConversationEntity::class,
        GroupConversationEntity::class,
        GroupConversationParticipantsCrossRef::class,
        ConversationMessageEntity::class,
        ConversationMessageOutboxEntity::class,
        PendingMessageAcksEntity::class,
        PendingMessageReactionEntity::class,
        PendingMessageActionEntity::class,
        MessageUploadsEntity::class,
        MediaDownloadEntity::class,
        MediaDownloadSettingsEntity::class,
        StatusEntity::class,
        StatusViewerEntity::class,
        StatusViewReceiptEntity::class,
        StatusOutboxEntity::class,
        PrivacySettingsEntity::class,
    ]
)
@ColumnTypeConverters(
    CommonColumnTypeConverters::class,
    ConversationColumnTypeConverters::class,
    StatusColumnTypeConverters::class
)
@ConstructedBy(HowzappDatabaseConstructor::class)
internal abstract class HowzappRoomDatabase : RoomDatabase() {
    abstract val userDao: UserDao
    abstract val conversationDao: ConversationDao
    abstract val conversationMessageDao: ConversationMessageDao
    abstract val conversationMessageOutboxDao: ConversationMessageOutboxDao
    abstract val pendingMessageAcksDao: PendingMessageAcksDao
    abstract val pendingMessageReactionDao: PendingMessageReactionDao
    abstract val pendingMessageActionDao: PendingMessageActionDao
    abstract val messageUploadsDao: MessageUploadsDao
    abstract val mediaDownloadDao: MediaDownloadDao
    abstract val mediaDownloadSettingsDao: MediaDownloadSettingsDao
    abstract val statusDao: StatusDao
    abstract val statusViewerDao: StatusViewerDao
    abstract val statusViewReceiptDao: StatusViewReceiptDao
    abstract val statusOutboxDao: StatusOutboxDao
    abstract val privacySettingsDao: PrivacySettingsDao
}

@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
internal expect object HowzappDatabaseConstructor : RoomDatabaseConstructor<HowzappRoomDatabase> {
    override fun initialize(): HowzappRoomDatabase
}