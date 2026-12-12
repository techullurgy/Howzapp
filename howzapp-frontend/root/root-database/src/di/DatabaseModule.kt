@file:Suppress("unused")

package com.techullurgy.howzapp.root.database.di

import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageActionDao
import com.techullurgy.howzapp.feature.profile.db.dao.PrivacySettingsDao
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.root.database.HowzappDatabaseImpl
import androidx.room3.RoomDatabase
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageDao
import com.techullurgy.howzapp.feature.chats.db.dao.ConversationMessageOutboxDao
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadDao
import com.techullurgy.howzapp.feature.chats.db.dao.MediaDownloadSettingsDao
import com.techullurgy.howzapp.feature.chats.db.dao.MessageUploadsDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageAcksDao
import com.techullurgy.howzapp.feature.chats.db.dao.PendingMessageReactionDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusOutboxDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewReceiptDao
import com.techullurgy.howzapp.feature.status.db.dao.StatusViewerDao
import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.root.database.HowzappRoomDatabase
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope

@Module
internal expect class PlatformModule {
    @Singleton
    internal fun roomDatabaseBuilder(@Provided scope: Scope): RoomDatabase.Builder<HowzappRoomDatabase>
}

@Module
internal class DatabaseDaoModule {
    @Singleton internal fun userDao(db: HowzappRoomDatabase): UserDao = db.userDao
    @Singleton internal fun conversationDao(db: HowzappRoomDatabase): ConversationDao = db.conversationDao
    @Singleton internal fun conversationMessageDao(db: HowzappRoomDatabase): ConversationMessageDao = db.conversationMessageDao
    @Singleton internal fun conversationMessageOutboxDao(db: HowzappRoomDatabase): ConversationMessageOutboxDao = db.conversationMessageOutboxDao
    @Singleton internal fun pendingMessageAcksDao(db: HowzappRoomDatabase): PendingMessageAcksDao = db.pendingMessageAcksDao
    @Singleton internal fun pendingMessageReactionDao(db: HowzappRoomDatabase): PendingMessageReactionDao = db.pendingMessageReactionDao
    @Singleton internal fun pendingMessageActionDao(db: HowzappRoomDatabase): PendingMessageActionDao = db.pendingMessageActionDao
    @Singleton internal fun messageUploadsDao(db: HowzappRoomDatabase): MessageUploadsDao = db.messageUploadsDao
    @Singleton internal fun mediaDownloadDao(db: HowzappRoomDatabase): MediaDownloadDao = db.mediaDownloadDao
    @Singleton internal fun mediaDownloadSettingsDao(db: HowzappRoomDatabase): MediaDownloadSettingsDao = db.mediaDownloadSettingsDao
    @Singleton internal fun statusDao(db: HowzappRoomDatabase): StatusDao = db.statusDao
    @Singleton internal fun statusViewerDao(db: HowzappRoomDatabase): StatusViewerDao = db.statusViewerDao
    @Singleton internal fun statusViewReceiptDao(db: HowzappRoomDatabase): StatusViewReceiptDao = db.statusViewReceiptDao
    @Singleton internal fun statusOutboxDao(db: HowzappRoomDatabase): StatusOutboxDao = db.statusOutboxDao
    @Singleton internal fun privacySettingsDao(db: HowzappRoomDatabase): PrivacySettingsDao = db.privacySettingsDao
}

@Module(includes = [PlatformModule::class, DatabaseDaoModule::class])
class MainDatabaseModule {
    @Singleton
    internal fun howzappRoomDatabase(
        builder: RoomDatabase.Builder<HowzappRoomDatabase>
    ): HowzappRoomDatabase = builder.build()

    /** Transactions for the feature repositories (not picked up by scanning: this module scans no package). */
    @Singleton
    internal fun database(db: HowzappRoomDatabase): Database = HowzappDatabaseImpl(db)
}