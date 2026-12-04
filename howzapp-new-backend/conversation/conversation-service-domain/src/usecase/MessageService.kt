package com.techullurgy.howzapp.server.conversation.domain.usecase

import java.time.Duration
import com.techullurgy.howzapp.server.conversation.domain.model.PollOptionEdit
import com.techullurgy.howzapp.server.conversation.domain.model.PollOption
import com.techullurgy.howzapp.server.conversation.domain.InvalidPollEdit
import com.techullurgy.howzapp.server.conversation.domain.PollClosed
import com.techullurgy.howzapp.server.conversation.domain.DeleteWindowPassed
import com.techullurgy.howzapp.server.conversation.domain.EditWindowPassed
import com.techullurgy.howzapp.server.conversation.domain.InvalidMessage
import com.techullurgy.howzapp.server.conversation.domain.InvalidPollVote
import com.techullurgy.howzapp.server.conversation.domain.InvalidReaction
import com.techullurgy.howzapp.server.conversation.domain.InvalidReply
import com.techullurgy.howzapp.server.conversation.domain.MessageDeleted
import com.techullurgy.howzapp.server.conversation.domain.NotAPoll
import com.techullurgy.howzapp.server.conversation.domain.NotEditable
import com.techullurgy.howzapp.server.conversation.domain.SenderOnly
import com.techullurgy.howzapp.server.conversation.domain.model.ChatEvent
import com.techullurgy.howzapp.server.conversation.domain.model.ChatNotification
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.Message
import com.techullurgy.howzapp.server.conversation.domain.model.MessageContent
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.model.MessageView
import com.techullurgy.howzapp.server.conversation.domain.model.Reaction
import com.techullurgy.howzapp.server.conversation.domain.port.ChatNotifier
import com.techullurgy.howzapp.server.conversation.domain.port.ConversationRepository
import com.techullurgy.howzapp.server.conversation.domain.port.MessageRepository
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Sending and changing messages. Every change is announced to the participants as a hint to refetch. */
@Service
class MessageService(
    private val conversations: ConversationRepository,
    private val messages: MessageRepository,
    private val log: MessageLog,
    private val viewer: MessageViewer,
    private val notifier: ChatNotifier,
    private val clock: Clock,
) {
    /**
     * Stores the message and triggers a sync for every participant. A resend with the same [localBatchId] returns the
     * stored message and changes nothing.
     */
    @Transactional
    suspend fun send(
        actor: Actor,
        conversationId: ConversationId,
        localBatchId: String,
        content: MessageContent,
        replyTo: MessageId?,
    ): MessageView {
        if (localBatchId.isBlank() || localBatchId.length > Message.MAX_BATCH_ID) throw InvalidMessage("localBatchId must be 1..${Message.MAX_BATCH_ID} characters")
        val accepted = accept(content)
        val conversation = conversations.memberConversation(actor, conversationId)
        messages.findByBatch(conversationId, actor.userId, localBatchId)?.let { return viewer.views(actor.userId, conversation, listOf(it)).single() }
        if (replyTo != null && messages.findById(conversationId, replyTo) == null) throw InvalidReply()

        val appended = log.append(conversationId, actor.userId, accepted, replyTo, localBatchId)
        if (appended.created) notifier.notify(conversation.memberIds.notifyAll(ChatEvent.SyncTrigger))
        return viewer.views(actor.userId, conversation, listOf(appended.message)).single()
    }

    @Transactional
    suspend fun edit(actor: Actor, conversationId: ConversationId, messageId: MessageId, text: String) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId, forUpdate = true)
        if (message.senderId != actor.userId) throw SenderOnly()
        if (message.deleted) throw MessageDeleted()
        if (message.content !is MessageContent.Text) throw NotEditable()
        requireWithin(message, Message.EDIT_WINDOW) { EditWindowPassed() }
        messages.update(message.copy(content = MessageContent.Text(validText(text)), edited = true))
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /** Deletes the actor's own message for everyone. Deleting again changes nothing. */
    @Transactional
    suspend fun delete(actor: Actor, conversationId: ConversationId, messageId: MessageId) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId, forUpdate = true)
        if (message.senderId != actor.userId) throw SenderOnly()
        if (message.deleted) return
        requireWithin(message, Message.DELETE_FOR_EVERYONE_WINDOW) { DeleteWindowPassed() }
        messages.update(message.copy(deleted = true))
        messages.clearReactions(messageId)
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /** Hides any message from the actor only (all their devices are told); others still see it. Repeating changes nothing. */
    suspend fun deleteForMe(actor: Actor, conversationId: ConversationId, messageId: MessageId) {
        conversations.memberConversation(actor, conversationId)
        messages.existing(conversationId, messageId)
        if (messages.hide(messageId, actor.userId)) {
            notifier.notify(listOf(ChatNotification(actor.userId, ChatEvent.MessageUpdated(conversationId, messageId))))
        }
    }

    /** The poll's sender closes it: the votes stay, no more are taken. Closing again changes nothing. */
    @Transactional
    suspend fun closePoll(actor: Actor, conversationId: ConversationId, messageId: MessageId) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId, forUpdate = true)
        if (message.senderId != actor.userId) throw SenderOnly()
        if (message.deleted) throw MessageDeleted()
        val poll = message.content as? MessageContent.Poll ?: throw NotAPoll()
        if (poll.closed) return
        messages.update(message.copy(content = poll.copy(closed = true)))
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /**
     * The poll's sender changes its question and options while it is open, within [Message.EDIT_WINDOW]. Options with
     * an id keep their votes, new ones get the next free `option_N` id, removed ones lose their votes.
     */
    @Transactional
    suspend fun editPoll(actor: Actor, conversationId: ConversationId, messageId: MessageId, question: String, options: List<PollOptionEdit>) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId, forUpdate = true)
        if (message.senderId != actor.userId) throw SenderOnly()
        if (message.deleted) throw MessageDeleted()
        val poll = message.content as? MessageContent.Poll ?: throw NotAPoll()
        if (poll.closed) throw PollClosed()
        requireWithin(message, Message.EDIT_WINDOW) { EditWindowPassed() }

        val title = question.trim()
        val edits = options.map { it.copy(title = it.title.trim()) }
        if (title.isEmpty()) throw InvalidPollEdit("A poll needs a question")
        if (edits.size !in MessageContent.Poll.MIN_OPTIONS..MessageContent.Poll.MAX_OPTIONS) {
            throw InvalidPollEdit("A poll needs ${MessageContent.Poll.MIN_OPTIONS}..${MessageContent.Poll.MAX_OPTIONS} options")
        }
        if (edits.any { it.title.isEmpty() } || edits.map { it.title }.toSet().size != edits.size) throw InvalidPollEdit("Options need distinct titles")
        val kept = edits.mapNotNull { it.id }
        if (kept.toSet().size != kept.size || kept.any { id -> poll.options.none { it.id == id } }) throw InvalidPollEdit("Unknown poll option")

        val used = poll.options.map { it.id }.toMutableSet()
        var next = 1
        fun freshId(): String {
            while ("option_$next" in used) next++
            return "option_$next".also { used += it }
        }
        val edited = edits.map { edit ->
            val existing = edit.id?.let { id -> poll.options.first { it.id == id } }
            existing?.copy(title = edit.title) ?: PollOption(freshId(), edit.title)
        }
        messages.update(message.copy(content = poll.copy(question = title, options = edited), edited = true))
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /** Sets (or with a null/blank [emoji] removes) the actor's one reaction on the message. */
    suspend fun react(actor: Actor, conversationId: ConversationId, messageId: MessageId, emoji: String?) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId)
        if (message.deleted) throw MessageDeleted()
        val trimmed = emoji?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            if (!messages.removeReaction(messageId, actor.userId)) return
        } else {
            if (trimmed.length > Reaction.MAX_EMOJI) throw InvalidReaction()
            messages.setReaction(messageId, Reaction(actor.userId, trimmed, clock.now()))
        }
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /** Starring is personal: only the actor's own devices hear about it. */
    suspend fun star(actor: Actor, conversationId: ConversationId, messageId: MessageId, starred: Boolean) {
        conversations.memberConversation(actor, conversationId)
        messages.existing(conversationId, messageId)
        if (messages.setStar(messageId, actor.userId, starred)) {
            notifier.notify(listOf(ChatNotification(actor.userId, ChatEvent.MessageUpdated(conversationId, messageId))))
        }
    }

    /** Replaces the actor's choices in a poll (empty removes the vote). */
    @Transactional
    suspend fun votePoll(actor: Actor, conversationId: ConversationId, messageId: MessageId, optionIds: List<String>) {
        val conversation = conversations.memberConversation(actor, conversationId)
        val message = messages.existing(conversationId, messageId, forUpdate = true)
        if (message.deleted) throw MessageDeleted()
        val poll = message.content as? MessageContent.Poll ?: throw NotAPoll()
        if (poll.closed) throw PollClosed()
        val chosen = optionIds.toSet()
        if (!poll.multipleAnswers && chosen.size > 1) throw InvalidPollVote("This poll takes one answer")
        if (chosen.any { id -> poll.options.none { it.id == id } }) throw InvalidPollVote("Unknown poll option")
        val voted = poll.copy(
            options = poll.options.map { option ->
                val others = option.voters - actor.userId
                option.copy(voters = if (option.id in chosen) others + actor.userId else others)
            },
        )
        messages.update(message.copy(content = voted))
        notifier.notify(conversation.memberIds.notifyAll(ChatEvent.MessageUpdated(conversationId, messageId)))
    }

    /** What a client may send: no system messages, non-empty text, sane polls (sent without votes). */
    private fun accept(content: MessageContent): MessageContent = when (content) {
        is MessageContent.Text -> MessageContent.Text(validText(content.text))
        is MessageContent.Poll -> {
            if (content.question.isBlank()) throw InvalidMessage("A poll needs a question")
            if (content.options.size !in MessageContent.Poll.MIN_OPTIONS..MessageContent.Poll.MAX_OPTIONS) {
                throw InvalidMessage("A poll needs ${MessageContent.Poll.MIN_OPTIONS}..${MessageContent.Poll.MAX_OPTIONS} options")
            }
            if (content.options.map { it.id }.toSet().size != content.options.size || content.options.any { it.id.isBlank() || it.title.isBlank() }) {
                throw InvalidMessage("Poll options need distinct ids and titles")
            }
            content.copy(options = content.options.map { it.copy(voters = emptyList()) }, closed = false)
        }
        is MessageContent.System -> throw InvalidMessage("Clients can't send system messages")
        is MessageContent.Other -> content
    }

    /** Throws [tooLate] once [window] since sending has passed. */
    private fun requireWithin(message: Message, window: Duration, tooLate: () -> Exception) {
        if (clock.now().isAfter(message.timestamp.plus(window))) throw tooLate()
    }

    private fun validText(text: String): String {
        if (text.isBlank()) throw InvalidMessage("Text must not be empty")
        if (text.length > Message.MAX_TEXT) throw InvalidMessage("Text is too long")
        return text
    }
}
