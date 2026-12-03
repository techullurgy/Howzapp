package com.techullurgy.howzapp.fakeserver.simulation

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.fakeserver.FakeServerConfig
import com.techullurgy.howzapp.fakeserver.chats.ChatService
import com.techullurgy.howzapp.fakeserver.chats.MessageSentListener
import com.techullurgy.howzapp.fakeserver.chats.PollVoteRequest
import com.techullurgy.howzapp.fakeserver.chats.SentMessage
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.status.StatusPostedListener
import com.techullurgy.howzapp.fakeserver.status.StatusService
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.users.UserService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * Makes the seeded users feel alive while nobody is signed in as them:
 * - a message to them is acknowledged as DELIVERED, then READ (the sender gets `chat.message_updated` each time);
 * - in a direct chat they come online, answer, and go offline again (`presence.changed`, `chat.sync_trigger`);
 * - they vote in polls and watch new statuses of their contacts (`status.viewed`).
 * Signing in as a seeded user (or connecting a websocket as them) stops the simulation for that user.
 */
class PeerSimulator(
    private val scope: CoroutineScope,
    private val store: FakeStore,
    private val hub: ConnectionHub,
    private val chats: ChatService,
    private val statuses: StatusService,
    private val users: UserService,
    private val clock: Clock,
    private val config: FakeServerConfig,
) : MessageSentListener, StatusPostedListener {

    private val log = LoggerFactory.getLogger(PeerSimulator::class.java)
    private val replyCounter = AtomicInteger()
    private val noUrls = MediaUrls("")

    fun isSimulated(userId: String): Boolean =
        config.simulatePeers && !hub.isConnected(userId) && store.tx { users[userId]?.simulated == true }

    override fun onMessageSent(message: SentMessage) {
        val peers = message.recipients.filter(::isSimulated)
        if (peers.isEmpty()) return
        val step = config.peerDelayMillis
        scope.launch {
            simulate(message.messageId) {
                peers.forEachIndexed { index, peer ->
                    delay(step / 2 + index * step / 4)
                    chats.ack(peer, message.conversationId, message.messageId, MessageAckTypeDto.DELIVERED)
                }
                val content = message.content
                if (content is MessageContentDto.PollMessageDto) {
                    peers.forEach { peer ->
                        val choice = content.options.getOrNull(replyCounter.getAndIncrement() % content.options.size)
                        choice?.let { chats.votePoll(peer, PollVoteRequest(message.conversationId, message.messageId, listOf(it.id))) }
                    }
                }
                val replier = peers.singleOrNull()?.takeIf { message.direct && !isSimulated(message.senderId) }
                if (replier == null) {
                    peers.forEachIndexed { index, peer ->
                        delay(step + index * step / 2)
                        chats.ack(peer, message.conversationId, message.messageId, MessageAckTypeDto.READ)
                    }
                } else {
                    reply(replier, message)
                }
            }
        }
    }

    private suspend fun reply(peer: String, message: SentMessage) {
        val step = config.peerDelayMillis
        val wasOnline = store.tx { users[peer]?.forcedOnline == true }
        if (!wasOnline) users.setForcedOnline(peer, true)
        delay(step)
        chats.ack(peer, message.conversationId, message.messageId, MessageAckTypeDto.READ)
        delay(step)
        if (isSimulated(peer)) {
            chats.sendAs(peer, message.conversationId, MessageContentDto.TextMessageDto(replyTo(message.content)), noUrls)
        }
        if (!wasOnline) {
            delay(step * 2)
            users.setForcedOnline(peer, false)
        }
    }

    private fun replyTo(content: MessageContentDto): String = when (content) {
        is MessageContentDto.TextMessageDto -> when {
            content.text.trim().endsWith("?") -> "Good question 🤔 let me check and get back to you"
            content.text.contains("hi", ignoreCase = true) || content.text.contains("hello", ignoreCase = true) -> "Hey! 👋"
            else -> TEXT_REPLIES[replyCounter.getAndIncrement() % TEXT_REPLIES.size]
        }
        is MessageContentDto.ImageMessageDto -> "Nice photo${if (content.medias.size > 1) "s" else ""}! 📸"
        is MessageContentDto.VideoMessageDto, is MessageContentDto.GifMessageDto -> "Haha, watching it now 🎬"
        is MessageContentDto.VoiceMessageDto -> "Got your voice note 🎧"
        is MessageContentDto.AudioMessageDto -> "Great track 🎶"
        is MessageContentDto.DocumentMessageDto -> "Thanks, I'll read ${content.fileName} later 📄"
        is MessageContentDto.LocationMessageDto -> "On my way 🚗"
        is MessageContentDto.ContactMessageDto -> "Saved ${content.contact.name}'s number 👍"
        is MessageContentDto.PollMessageDto -> "Voted ✅"
        is MessageContentDto.StickerMessageDto -> "😂"
        is MessageContentDto.CallMessageDto -> "Sorry, I missed your call. Calling you back soon!"
        is MessageContentDto.SystemMessageDto -> "👍"
    }

    override fun onStatusPosted(ownerId: String, statusId: String, audience: Set<String>) {
        val watchers = audience.filter(::isSimulated)
        if (watchers.isEmpty()) return
        scope.launch {
            watchers.forEachIndexed { index, viewer ->
                delay(config.peerDelayMillis * (index + 1))
                simulate(statusId) { statuses.view(viewer, statusId, ownerId, clock.now()) }
            }
        }
    }

    /** Runs one simulated step; a failure (the chat or status changed meanwhile) is logged, cancellation passes. */
    private suspend fun simulate(subject: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            log.warn("Peer simulation for {} failed: {}", subject, e.message)
        }
    }

    private companion object {
        val TEXT_REPLIES = listOf(
            "Sounds good! 😊",
            "Haha totally 😂",
            "Sure, let's do it",
            "Okay 👍",
            "I'll let you know in a bit",
            "Wait, really? 😮",
        )
    }
}
