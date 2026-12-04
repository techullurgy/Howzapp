package com.techullurgy.howzapp.server.conversation.domain.fakes

import com.techullurgy.howzapp.server.conversation.domain.usecase.ConversationService
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageLog
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageService
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageViewer
import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.SyncService
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId

/** The use cases wired over one [FakeChatStore], with users ann, bob, cid and dan known. */
class ChatFixture {
    val store = FakeChatStore().apply { users += listOf(ANN, BOB, CID, DAN).map { it.userId } }
    val notifier = RecordingNotifier()
    val clock = MutableClock()
    private val ids = SequentialIds()
    private val log = MessageLog(store, store, ids, clock)
    private val viewer = MessageViewer(store, store)
    val conversations = ConversationService(store, store, store, log, notifier, ids, clock)
    val messages = MessageService(store, store, log, viewer, notifier, clock)
    val receipts = ReceiptService(store, store, store, notifier, clock)
    val sync = SyncService(store, store, store, viewer, clock)

    companion object {
        val ANN = Actor(UserId("ann"))
        val BOB = Actor(UserId("bob"))
        val CID = Actor(UserId("cid"))
        val DAN = Actor(UserId("dan"))
    }
}
