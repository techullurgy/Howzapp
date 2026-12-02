package com.techullurgy.howzapp.root.di

import com.techullurgy.howzapp.feature.chats.domain.api.observers.ConversationSyncTriggerObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.MessageOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.observers.PendingMessageAcksUpstreamObserver
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
class SyncCoordinator(
    @Provided private val conversationSyncTriggerObserver: ConversationSyncTriggerObserver,
    @Provided private val messageOutboxUpstreamObserver: MessageOutboxUpstreamObserver,
    @Provided private val pendingMessageAcksUpstreamObserver: PendingMessageAcksUpstreamObserver,
) {
    fun start() {
        conversationSyncTriggerObserver.observe()
        messageOutboxUpstreamObserver.observe()
        pendingMessageAcksUpstreamObserver.observe()
    }
}
