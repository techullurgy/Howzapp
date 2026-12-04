package com.techullurgy.howzapp.server.conversation.domain.usecase

import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageView
import com.techullurgy.howzapp.server.conversation.domain.model.SyncPage
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.conversation.domain.port.ReceiptRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import org.springframework.stereotype.Service

/**
 * Catch-up sync and history paging. Serving a message to its recipient is recorded ("fetched"), so a recipient that
 * got it but never acknowledged delivery is asked again on its next connect.
 */
@Service
class SyncService(
    private val conversations: ConversationRepository,
    private val messages: MessageRepository,
    private val receipts: ReceiptRepository,
    private val viewer: MessageViewer,
    private val clock: Clock,
) {
    /** Every conversation of the actor; the client syncs each from its own last seqNo. */
    suspend fun handshake(actor: Actor): List<ConversationId> = conversations.conversationsOf(actor.userId).map { it.id }

    /** Messages after [lastSeqNo], oldest first; the client pages until it gets a short page. */
    suspend fun sync(actor: Actor, conversationId: ConversationId, lastSeqNo: Long, loadSize: Int): SyncPage {
        val conversation = conversations.memberConversation(actor, conversationId)
        val page = messages.after(conversationId, lastSeqNo, loadSize.asPageSize())
        return SyncPage(
            conversationId = conversationId,
            messages = served(actor, page) { viewer.views(actor.userId, conversation, it) },
            pendingAcks = receipts.pendingFor(actor.userId, conversationId, MAX_PENDING),
        )
    }

    /** Messages before [keySeqNo], newest first (`Long.MAX_VALUE` = the newest page). */
    suspend fun history(actor: Actor, conversationId: ConversationId, keySeqNo: Long, loadSize: Int): List<MessageView> {
        val conversation = conversations.memberConversation(actor, conversationId)
        val page = messages.before(conversationId, keySeqNo, loadSize.asPageSize())
        return served(actor, page) { viewer.views(actor.userId, conversation, it) }
    }

    private suspend fun served(actor: Actor, page: List<Message>, view: suspend (List<Message>) -> List<MessageView>): List<MessageView> {
        val incoming = page.filter { it.senderId != actor.userId }.map(Message::id)
        if (incoming.isNotEmpty()) receipts.markFetched(actor.userId, incoming, clock.now())
        return view(page)
    }

    companion object {
        /** Acks owed in one conversation that one sync response lists at most. */
        const val MAX_PENDING = 500
    }
}
