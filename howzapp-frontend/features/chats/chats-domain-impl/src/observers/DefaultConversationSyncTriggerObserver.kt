@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.events.ChatEvent
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.models.PendingMessageAcks
import com.techullurgy.howzapp.feature.chats.domain.api.observers.ConversationSyncTriggerObserver
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.SaveMessagesToLocalDatabaseTask
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.ConversationsSyncWithServerTask
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.MessageReceiptsRequiredHandlerTask
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.MessageUpdatesHandlerTask
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ResolveUsersUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
class DefaultConversationSyncTriggerObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val chatSyncManager: ChatSyncManager,
    @Provided private val saveMessagesToLocalDatabaseTask: SaveMessagesToLocalDatabaseTask,
    @Provided private val resolveUsersUseCase: ResolveUsersUseCase,
) : ConversationSyncTriggerObserver {

    private var observationJob: Job? = null
    private var reconnectSyncJob: Job? = null

    private val observationFlow = chatSyncManager.events
        .onEach { event ->
            when (event) {
                is ChatEvent.Incoming.MessageUpdateEvent -> {
                    MessageUpdatesHandlerTask(conversationRepository).invoke(
                        conversationId = event.conversationId,
                        messageId = event.messageId
                    )
                }
                is ChatEvent.Incoming.ReceivedRequiredEvent -> {
                    MessageReceiptsRequiredHandlerTask(conversationRepository).invoke(
                        ack = PendingMessageAcks(
                            id = "${event.conversationId}_${event.messageId}_DELIVERY",
                            conversationId = event.conversationId,
                            messageId = event.messageId,
                            ack = MessageAcks.DeliveryReceipt
                        ),
                        timestamp = event.timestamp
                    )
                }
                is ChatEvent.Incoming.ReadRequiredEvent -> {
                    MessageReceiptsRequiredHandlerTask(conversationRepository).invoke(
                        ack = PendingMessageAcks(
                            id = "${event.conversationId}_${event.messageId}_READ",
                            conversationId = event.conversationId,
                            messageId = event.messageId,
                            ack = MessageAcks.ReadReceipt
                        ),
                        timestamp = event.timestamp
                    )
                }
                ChatEvent.Incoming.SyncTriggerEvent -> {
                    syncWithServer()
                }
            }
        }

    private suspend fun syncWithServer() = ConversationsSyncWithServerTask(
        conversationRepository = conversationRepository,
        saveMessagesToLocalDatabaseTask = saveMessagesToLocalDatabaseTask,
        resolveUsers = resolveUsersUseCase,
    ).invoke()

    override fun observe() {
        if (observationJob?.isActive != true) {
            observationJob = observationFlow.launchIn(scope)
        }

        if (reconnectSyncJob?.isActive != true) {
            reconnectSyncJob = chatSyncManager.connectionState
                .filter { it == AppConnectionState.Connected }
                .onEach {
                    syncWithServer()
                }
                .launchIn(scope)
        }
    }
}
