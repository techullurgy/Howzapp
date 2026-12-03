@file:Suppress("unused")

package com.techullurgy.howzapp.feature.chats.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxEntry
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageOutboxStatus
import com.techullurgy.howzapp.feature.chats.domain.api.observers.MessageOutboxUpstreamObserver
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.ConversationRepository
import com.techullurgy.howzapp.feature.chats.domain.api.sync.ChatSyncManager
import com.techullurgy.howzapp.feature.chats.domain.api.tasks.MessageFileUploadTask
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.NewMessageUpstreamTask
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.OutboxUploadFailedException
import com.techullurgy.howzapp.feature.chats.domain.impl.tasks.PendingToReadyOutboxConverterTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Duration.Companion.seconds

/**
 * Sends outbox entries to the server, preserving order within each conversation.
 *
 * Only the oldest unsent entry of a conversation (its "head") is ever processed. While the head
 * is FAILED or CANCELLED, every later entry of that conversation stays pending; the line moves
 * again only once the head is deleted from the outbox or retried and sent successfully.
 * Different conversations are processed in parallel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton(binds = [MessageOutboxUpstreamObserver::class])
internal class DefaultMessageOutboxUpstreamObserver(
    @Provided private val conversationRepository: ConversationRepository,
    @Provided private val scope: CoroutineScope,
    @Provided private val messageFileUploadTask: MessageFileUploadTask,
    private val chatSyncManager: ChatSyncManager,
) : MessageOutboxUpstreamObserver {

    override fun observe() {
        chatSyncManager.connectionState
            .flatMapLatest {
                if (it is AppConnectionState.Connected) {
                    sendInOrder()
                } else emptyFlow()
            }
            .launchIn(scope)
    }

    /**
     * All dispatch state lives in this single collector, so it needs no locking and resets on
     * every reconnect. Processing jobs are children of the flow, so a disconnect cancels them
     * and the entry is picked up again as the head on reconnect.
     */
    private fun sendInOrder(): Flow<Unit> = channelFlow {
        val dispatcher = OutboxHeadDispatcher()
        val finished = Channel<ProcessingFinished>(Channel.UNLIMITED)

        merge(
            conversationRepository.findIncompletedOutboxEntries().map { DispatchSignal.Snapshot(it) },
            finished.receiveAsFlow()
        ).collect { signal ->
            when (signal) {
                is DispatchSignal.Snapshot -> dispatcher.onSnapshot(signal.entries)
                is ProcessingFinished -> dispatcher.onFinished(signal.entryId, signal.sent)
            }

            dispatcher.nextHeads().forEach { head ->
                launch {
                    val sent = processEntry(head)
                    finished.send(ProcessingFinished(head.id, sent))
                }
            }
        }
    }

    /**
     * @return true when the entry was sent and marked complete, false when it ended up FAILED.
     */
    private suspend fun processEntry(entry: MessageOutboxEntry): Boolean {
        val readyEntry = try {
            if (entry.status == MessageOutboxStatus.PENDING) {
                PendingToReadyOutboxConverterTask(
                    conversationRepository = conversationRepository,
                    messageFileUploadTask = messageFileUploadTask
                ).invoke(entry)
            } else {
                entry
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: OutboxUploadFailedException) {
            // Converter already marked the batch FAILED; nothing to send.
            return false
        } catch (e: Exception) {
            e.printStackTrace()
            conversationRepository.updateMessageOutboxStateTo(entry.batchId, MessageOutboxStatus.FAILED)
            return false
        }

        var lastError: Throwable? = null

        for (attempt in 0..MAX_RETRIES) {
            try {
                NewMessageUpstreamTask(conversationRepository).invoke(readyEntry)

                conversationRepository.markOutboxEntryAsComplete(entry.id)
                return true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (attempt < MAX_RETRIES) {
                    delay((1L shl attempt).seconds)
                }
            }
        }

        lastError?.printStackTrace()
        conversationRepository.updateMessageOutboxStateTo(entry.batchId, MessageOutboxStatus.FAILED)
        return false
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}

private sealed interface DispatchSignal {
    data class Snapshot(val entries: List<MessageOutboxEntry>) : DispatchSignal
}

private data class ProcessingFinished(val entryId: String, val sent: Boolean) : DispatchSignal

/**
 * Decides which entry of each conversation may be processed next. Not thread-safe; it is
 * confined to the collector in [DefaultMessageOutboxUpstreamObserver.sendInOrder].
 */
internal class OutboxHeadDispatcher {
    private var latest: List<MessageOutboxEntry> = emptyList()
    private val inFlight = mutableSetOf<String>()

    // Sent and marked complete, but the outbox may not have re-emitted without it yet.
    private val sent = mutableSetOf<String>()

    // Failed, but the outbox may not have re-emitted it as FAILED yet. Without this, a stale
    // snapshot that still shows the entry as PENDING/READY would retry it straight away.
    private val failedUnconfirmed = mutableSetOf<String>()

    fun onSnapshot(entries: List<MessageOutboxEntry>) {
        latest = entries
        val presentIds = entries.mapTo(mutableSetOf()) { it.id }
        sent.retainAll(presentIds)
        failedUnconfirmed.retainAll(presentIds)
    }

    fun onFinished(entryId: String, wasSent: Boolean) {
        inFlight.remove(entryId)
        if (wasSent) sent.add(entryId) else failedUnconfirmed.add(entryId)
    }

    /** Heads that are ready to process now; they are marked in flight. */
    fun nextHeads(): List<MessageOutboxEntry> =
        latest
            .groupBy { it.conversationId }
            .values
            .mapNotNull { conversationEntries ->
                val head = conversationEntries
                    .sortedWith(compareBy<MessageOutboxEntry>({ it.timestamp }, { it.id }))
                    .firstOrNull { it.id !in sent }
                    ?: return@mapNotNull null

                when {
                    head.id in inFlight -> null
                    head.status.isFailed -> {
                        // The FAILED/CANCELLED state is now visible; a later PENDING/READY
                        // emission of this entry means the user retried it.
                        failedUnconfirmed.remove(head.id)
                        null
                    }
                    head.id in failedUnconfirmed -> null
                    else -> head
                }
            }
            .onEach { inFlight.add(it.id) }
}
