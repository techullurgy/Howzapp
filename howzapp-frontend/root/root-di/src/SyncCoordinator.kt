package com.techullurgy.howzapp.root.di

import com.techullurgy.howzapp.feature.chats.domain.api.observers.ConversationSyncTriggerObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.MediaDownloadObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.MessageOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.PendingMessageAcksUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.PendingMessageReactionsUpstreamObserver
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusExpiryObserver
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusSyncTriggerObserver
import com.techullurgy.howzapp.feature.status.domain.api.observers.StatusViewReceiptsUpstreamObserver
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
class SyncCoordinator(
    @Provided private val conversationSyncTriggerObserver: ConversationSyncTriggerObserver,
    @Provided private val messageOutboxUpstreamObserver: MessageOutboxUpstreamObserver,
    @Provided private val pendingMessageAcksUpstreamObserver: PendingMessageAcksUpstreamObserver,
    @Provided private val pendingMessageReactionsUpstreamObserver: PendingMessageReactionsUpstreamObserver,
    @Provided private val mediaDownloadObserver: MediaDownloadObserver,
    @Provided private val statusSyncTriggerObserver: StatusSyncTriggerObserver,
    @Provided private val statusOutboxUpstreamObserver: StatusOutboxUpstreamObserver,
    @Provided private val statusViewReceiptsUpstreamObserver: StatusViewReceiptsUpstreamObserver,
    @Provided private val statusExpiryObserver: StatusExpiryObserver,
) {
    fun start() {
        conversationSyncTriggerObserver.observe()
        messageOutboxUpstreamObserver.observe()
        pendingMessageAcksUpstreamObserver.observe()
        pendingMessageReactionsUpstreamObserver.observe()
        mediaDownloadObserver.observe()
        statusSyncTriggerObserver.observe()
        statusOutboxUpstreamObserver.observe()
        statusViewReceiptsUpstreamObserver.observe()
        statusExpiryObserver.observe()
    }
}
