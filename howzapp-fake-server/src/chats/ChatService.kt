package com.techullurgy.howzapp.fakeserver.chats

import com.techullurgy.howzapp.fakeserver.core.unprocessable
import com.techullurgy.howzapp.common.requests.EditPollRequest
import com.techullurgy.howzapp.common.requests.ClosePollRequest
import com.techullurgy.howzapp.common.dto.PollOptionDto
import com.techullurgy.howzapp.common.dto.MessageLimits
import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.requests.CreateGroupRequest
import com.techullurgy.howzapp.common.requests.UpdateGroupRequest
import com.techullurgy.howzapp.common.requests.EditMessageRequest
import com.techullurgy.howzapp.common.requests.StarMessageRequest
import com.techullurgy.howzapp.common.requests.PollVoteRequest
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.dto.MessageReactionDto
import com.techullurgy.howzapp.common.dto.SystemEventDto
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.Ids
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.core.forbidden
import com.techullurgy.howzapp.fakeserver.core.notFound
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.realtime.Delivery
import com.techullurgy.howzapp.fakeserver.store.ConversationRecord
import com.techullurgy.howzapp.fakeserver.store.ConversationType
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.store.MessageRecord
import com.techullurgy.howzapp.fakeserver.store.StoreData

/** What the peer simulator needs to know about a message that was just sent. */
data class SentMessage(
    val conversationId: String,
    val messageId: String,
    val senderId: String,
    val content: MessageContentDto,
    val recipients: Set<String>,
    val direct: Boolean,
)

fun interface MessageSentListener {
    fun onMessageSent(message: SentMessage)
}

/** Conversations, messages, receipts, reactions and sync (conversation-service + sync-service). */
class ChatService(
    private val store: FakeStore,
    private val hub: ConnectionHub,
    private val clock: Clock,
) {
    private val listeners = mutableListOf<MessageSentListener>()

    fun addListener(listener: MessageSentListener) {
        listeners += listener
    }

    // ---- Sync ------------------------------------------------------------------------------------------------------

    /** Every conversation of the user: the client syncs each from its own last seqNo (and skips unknown ones). */
    fun handshake(userId: String): List<String> = store.tx { conversationsOf(userId).map { it.conversationId } }

    fun sync(userId: String, conversationId: String, lastSeqNo: Long, loadSize: Int, urls: MediaUrls) =
        store.tx {
            val conversation = memberConversation(userId, conversationId)
            val page = conversation.messages.filter { it.seqNo > lastSeqNo }.take(loadSize.coerceIn(1, MAX_PAGE))
            page.forEach { it.fetchedBy += userId }
            SyncConversationResponse(
                conversationId = conversationId,
                messages = page.map { it.viewFor(userId, conversation).public(urls) },
                pendingSyncDto = conversation.messages.mapNotNull { it.pendingSyncFor(userId) },
            )
        }

    /** Messages older than [keySeqNo], newest first (`Long.MAX_VALUE` = the newest page). */
    fun history(userId: String, conversationId: String, keySeqNo: Long, loadSize: Int, urls: MediaUrls) =
        store.tx {
            val conversation = memberConversation(userId, conversationId)
            val page = conversation.messages.asReversed().filter { it.seqNo < keySeqNo }.take(loadSize.coerceIn(1, MAX_PAGE))
            page.forEach { it.fetchedBy += userId }
            MessageHistoryResponse(conversationId, page.map { it.viewFor(userId, conversation).public(urls) })
        }

    /** On connect: ask for delivery acks of messages this user fetched but never acknowledged. */
    fun receiptsRequiredOnConnect(userId: String): List<Delivery> = store.tx {
        conversationsOf(userId).flatMap { conversation ->
            conversation.messages
                .filter { it.senderId != userId && !it.deleted && userId in it.fetchedBy }
                .filter { userId !in it.deliveredTo && userId !in it.readBy }
                .map {
                    Delivery(userId, ChatServerEvents.DeliveryReceiptRequired(it.conversationId, it.messageId, it.timestamp))
                }
        }
    }

    // ---- Messages --------------------------------------------------------------------------------------------------

    fun send(userId: String, request: NewMessageRequest, urls: MediaUrls): NewMessageResponse {
        validate(request.messageContent)
        var sent: SentMessage? = null
        val (dto, deliveries) = store.tx {
            val conversation = memberConversation(userId, request.conversationId)
            val duplicate = conversation.messages.firstOrNull {
                it.senderId == userId && it.localBatchId == request.localBatchId
            }
            if (duplicate != null) return@tx duplicate.viewFor(userId, conversation) to emptyList<Delivery>()

            request.replyTo?.let { replyTo ->
                if (conversation.messages.none { it.messageId == replyTo }) badRequest("replyTo $replyTo is not in this conversation")
            }
            val message = appendMessage(
                conversation = conversation,
                senderId = userId,
                content = MediaUrls.stored(request.messageContent),
                replyTo = request.replyTo,
                localBatchId = request.localBatchId,
            )
            sent = SentMessage(
                conversationId = conversation.conversationId,
                messageId = message.messageId,
                senderId = userId,
                content = message.content,
                recipients = conversation.participants - userId,
                direct = conversation.type == ConversationType.DIRECT,
            )
            message.viewFor(userId, conversation) to syncTriggers(conversation.participants)
        }
        hub.dispatch(deliveries)
        sent?.let { message -> listeners.forEach { it.onMessageSent(message) } }
        return NewMessageResponse(originalMessage = dto.public(urls), localBatchId = request.localBatchId)
    }

    /** A recipient acknowledged delivery/reading; the sender hears about it when the aggregate state changes. */
    fun ack(userId: String, conversationId: String, messageId: String, type: MessageAckTypeDto) {
        val deliveries = store.tx {
            val conversation = memberConversation(userId, conversationId)
            val message = conversation.message(messageId)
            if (message.senderId == userId) return@tx emptyList<Delivery>()
            val before = message.deliveryStatus(conversation)
            val now = clock.now()
            message.deliveredTo.putIfAbsent(userId, now)
            if (type == MessageAckTypeDto.READ) message.readBy.putIfAbsent(userId, now)
            if (message.deliveryStatus(conversation) != before) {
                listOf(Delivery(message.senderId, ChatServerEvents.MessageUpdated(conversationId, messageId)))
            } else emptyList<Delivery>()
        }
        hub.dispatch(deliveries)
    }

    fun react(userId: String, conversationId: String, messageId: String, emoji: String?) {
        updateMessage(userId, conversationId, messageId) { message ->
            if (message.deleted) badRequest("The message was deleted")
            if (emoji.isNullOrBlank()) {
                message.reactions.remove(userId)
            } else {
                message.reactions[userId] = MessageReactionDto(emoji, userId, clock.now())
            }
        }
    }

    fun edit(userId: String, request: EditMessageRequest) {
        if (request.text.isBlank()) badRequest("Text must not be empty")
        updateMessage(userId, request.conversationId, request.messageId) { message ->
            if (message.senderId != userId) forbidden("Only the sender can edit a message")
            if (message.deleted) badRequest("The message was deleted")
            val content = message.content as? MessageContentDto.TextMessageDto ?: badRequest("Only text messages can be edited")
            requireWithin(message, MessageLimits.EDIT_WINDOW_MILLIS, "Messages can only be edited for 15 minutes")
            message.content = content.copy(text = request.text)
            message.edited = true
        }
    }

    fun delete(userId: String, conversationId: String, messageId: String) {
        updateMessage(userId, conversationId, messageId) { message ->
            if (message.senderId != userId) forbidden("Only the sender can delete a message for everyone")
            if (message.deleted) return@updateMessage
            requireWithin(message, MessageLimits.DELETE_FOR_EVERYONE_WINDOW_MILLIS, "Messages can only be deleted for everyone for 2 days")
            message.deleted = true
            message.reactions.clear()
        }
    }

    /** Hides a message from [userId] only; only their own devices refetch. */
    fun deleteForMe(userId: String, conversationId: String, messageId: String) {
        val changed = store.tx { memberConversation(userId, conversationId).message(messageId).hiddenFor.add(userId) }
        if (changed) hub.send(userId, ChatServerEvents.MessageUpdated(conversationId, messageId))
    }

    fun closePoll(userId: String, request: ClosePollRequest) {
        updateMessage(userId, request.conversationId, request.messageId) { message ->
            if (message.senderId != userId) forbidden("Only the sender can close a poll")
            if (message.deleted) unprocessable("The message was deleted")
            val poll = message.content as? MessageContentDto.PollMessageDto ?: unprocessable("Not a poll")
            message.content = poll.copy(closed = true)
        }
    }

    /** Options with an id keep their votes, new ones get the next free `option_N` id, missing ones are dropped. */
    fun editPoll(userId: String, request: EditPollRequest) {
        updateMessage(userId, request.conversationId, request.messageId) { message ->
            if (message.senderId != userId) forbidden("Only the sender can edit a poll")
            if (message.deleted) unprocessable("The message was deleted")
            val poll = message.content as? MessageContentDto.PollMessageDto ?: unprocessable("Not a poll")
            if (poll.closed) unprocessable("The poll is closed")
            requireWithin(message, MessageLimits.EDIT_WINDOW_MILLIS, "Messages can only be edited for 15 minutes")
            val question = request.question.trim()
            val edits = request.options.map { it.copy(title = it.title.trim()) }
            if (question.isEmpty()) badRequest("A poll needs a question")
            if (edits.size !in 2..12) badRequest("A poll needs 2..12 options")
            if (edits.any { it.title.isEmpty() } || edits.map { it.title }.toSet().size != edits.size) badRequest("Options need distinct titles")
            if (edits.any { edit -> edit.id != null && poll.options.none { it.id == edit.id } }) badRequest("Unknown poll option")
            val used = poll.options.map { it.id }.toMutableSet()
            var next = 1
            message.content = poll.copy(
                question = question,
                options = edits.map { edit ->
                    poll.options.firstOrNull { it.id == edit.id }?.copy(title = edit.title) ?: run {
                        while ("option_$next" in used) next++
                        PollOptionDto("option_$next".also { used += it }, edit.title, emptyList())
                    }
                },
            )
            message.edited = true
        }
    }

    fun star(userId: String, request: StarMessageRequest) {
        val changed = store.tx {
            val message = memberConversation(userId, request.conversationId).message(request.messageId)
            if (request.starred) message.starredBy.add(userId) else message.starredBy.remove(userId)
        }
        // Starring is personal: only the user's own devices refetch.
        if (changed) hub.send(userId, ChatServerEvents.MessageUpdated(request.conversationId, request.messageId))
    }

    fun votePoll(userId: String, request: PollVoteRequest) {
        updateMessage(userId, request.conversationId, request.messageId) { message ->
            val poll = message.content as? MessageContentDto.PollMessageDto ?: badRequest("Not a poll")
            if (poll.closed) unprocessable("The poll is closed")
            val chosen = request.optionIds.toSet()
            if (!poll.multipleAnswers && chosen.size > 1) badRequest("This poll takes one answer")
            if (chosen.any { id -> poll.options.none { it.id == id } }) badRequest("Unknown poll option")
            message.content = poll.copy(options = poll.options.map { option ->
                val others = option.voters - userId
                option.copy(voters = if (option.id in chosen) others + userId else others)
            })
        }
    }

    private fun requireWithin(message: MessageRecord, windowMillis: Long, tooLate: String) {
        if (clock.now() > message.timestamp + windowMillis) unprocessable(tooLate)
    }

    private fun updateMessage(userId: String, conversationId: String, messageId: String, change: (MessageRecord) -> Unit) {
        val deliveries = store.tx {
            val conversation = memberConversation(userId, conversationId)
            change(conversation.message(messageId))
            conversation.participants.map { Delivery(it, ChatServerEvents.MessageUpdated(conversationId, messageId)) }
        }
        hub.dispatch(deliveries)
    }

    // ---- Conversations (fake-only CRUD) ----------------------------------------------------------------------------

    fun conversations(userId: String, urls: MediaUrls): List<ConversationDto> = store.tx {
        conversationsOf(userId).map { it.viewFor(userId) }
    }.map { it.public(urls) }

    fun conversation(userId: String, conversationId: String, urls: MediaUrls): ConversationDto =
        store.tx { memberConversation(userId, conversationId).viewFor(userId) }.public(urls)

    fun createDirect(userId: String, peerId: String, urls: MediaUrls): ConversationDto {
        if (peerId == userId) badRequest("You can't start a chat with yourself")
        return store.tx {
            user(peerId)
            val conversation = directBetween(userId, peerId) ?: ConversationRecord(
                conversationId = Ids.new("c"),
                type = ConversationType.DIRECT,
                participants = linkedSetOf(userId, peerId),
                createdBy = userId,
                createdAt = clock.now(),
            ).also(::addConversation)
            conversation.viewFor(userId)
        }.public(urls)
    }

    fun createGroup(userId: String, request: CreateGroupRequest, urls: MediaUrls): ConversationDto {
        if (request.title.isBlank()) badRequest("A group needs a title")
        val (dto, deliveries) = store.tx {
            val members = (listOf(userId) + request.participantIds).distinct()
            members.forEach { user(it) }
            val conversation = ConversationRecord(
                conversationId = Ids.new("g"),
                type = ConversationType.GROUP,
                participants = members.toCollection(linkedSetOf()),
                title = request.title.trim(),
                avatarUrl = MediaUrls.toStoredOrNull(request.avatarUrl),
                admins = linkedSetOf(userId),
                createdBy = userId,
                createdAt = clock.now(),
            )
            addConversation(conversation)
            members.forEach { member -> systemMessage(conversation, userId, SystemEventDto.UserJoinedDto(member)) }
            conversation.viewFor(userId) to syncTriggers(conversation.participants)
        }
        hub.dispatch(deliveries)
        return dto.public(urls)
    }

    fun updateGroup(userId: String, conversationId: String, request: UpdateGroupRequest, urls: MediaUrls): ConversationDto {
        val (dto, deliveries) = store.tx {
            val conversation = adminGroup(userId, conversationId)
            request.title?.takeIf { it.isNotBlank() && it != conversation.title }?.let { newTitle ->
                systemMessage(conversation, userId, SystemEventDto.GroupNameChangedDto(conversation.title.orEmpty(), newTitle))
                conversation.title = newTitle
            }
            request.avatarUrl?.let { MediaUrls.toStored(it) }?.let { icon ->
                conversation.avatarUrl = icon
                systemMessage(conversation, userId, SystemEventDto.GroupIconChangedDto(icon))
            }
            conversation.viewFor(userId) to syncTriggers(conversation.participants)
        }
        hub.dispatch(deliveries)
        return dto.public(urls)
    }

    fun addParticipant(userId: String, conversationId: String, newUserId: String) {
        val deliveries = store.tx {
            val conversation = adminGroup(userId, conversationId)
            user(newUserId)
            if (conversation.participants.add(newUserId)) {
                systemMessage(conversation, userId, SystemEventDto.UserJoinedDto(newUserId))
            }
            syncTriggers(conversation.participants)
        }
        hub.dispatch(deliveries)
    }

    /** An admin removes [targetId], or a member removes themselves (leaves). */
    fun removeParticipant(userId: String, conversationId: String, targetId: String) {
        val deliveries = store.tx {
            val conversation = memberConversation(userId, conversationId)
            if (conversation.type != ConversationType.GROUP) badRequest("Only groups have members to remove")
            if (targetId != userId && userId !in conversation.admins) forbidden("Only admins can remove members")
            if (targetId !in conversation.participants) notFound("$targetId is not in this group")
            val notify = conversation.participants.toSet()
            systemMessage(conversation, userId, SystemEventDto.UserLeftDto(targetId))
            conversation.participants.remove(targetId)
            if (conversation.admins.remove(targetId) && conversation.admins.isEmpty()) {
                conversation.participants.firstOrNull()?.let { heir ->
                    conversation.admins += heir
                    systemMessage(conversation, heir, SystemEventDto.AdminPromotedDto(heir))
                }
            }
            syncTriggers(notify)
        }
        hub.dispatch(deliveries)
    }

    fun setAdmin(userId: String, conversationId: String, targetId: String, admin: Boolean) {
        val deliveries = store.tx {
            val conversation = adminGroup(userId, conversationId)
            if (targetId !in conversation.participants) notFound("$targetId is not in this group")
            val changed = if (admin) conversation.admins.add(targetId) else conversation.admins.remove(targetId)
            if (changed) {
                val event = if (admin) SystemEventDto.AdminPromotedDto(targetId) else SystemEventDto.AdminRemovedDto(targetId)
                systemMessage(conversation, userId, event)
            }
            syncTriggers(conversation.participants)
        }
        hub.dispatch(deliveries)
    }

    // ---- Helpers ---------------------------------------------------------------------------------------------------

    private fun StoreData.memberConversation(userId: String, conversationId: String): ConversationRecord {
        val conversation = conversation(conversationId)
        if (userId !in conversation.participants) forbidden("You are not in conversation $conversationId")
        return conversation
    }

    private fun StoreData.adminGroup(userId: String, conversationId: String): ConversationRecord {
        val conversation = memberConversation(userId, conversationId)
        if (conversation.type != ConversationType.GROUP) badRequest("Not a group")
        if (userId !in conversation.admins) forbidden("Only admins can do that")
        return conversation
    }

    private fun ConversationRecord.message(messageId: String): MessageRecord =
        messages.firstOrNull { it.messageId == messageId } ?: notFound("Unknown message $messageId")

    private fun appendMessage(
        conversation: ConversationRecord,
        senderId: String,
        content: MessageContentDto,
        replyTo: String? = null,
        localBatchId: String? = null,
    ): MessageRecord = MessageRecord(
        messageId = Ids.new("m"),
        conversationId = conversation.conversationId,
        seqNo = ++conversation.lastSeqNo,
        senderId = senderId,
        content = content,
        timestamp = clock.now(),
        replyTo = replyTo,
        localBatchId = localBatchId,
    ).also { conversation.messages += it }

    private fun systemMessage(conversation: ConversationRecord, actorId: String, event: SystemEventDto) {
        appendMessage(conversation, actorId, MessageContentDto.SystemMessageDto(event))
    }

    private fun syncTriggers(userIds: Collection<String>): List<Delivery> =
        userIds.map { Delivery(it, ChatServerEvents.SyncTrigger) }

    private fun validate(content: MessageContentDto) {
        when (content) {
            is MessageContentDto.TextMessageDto -> if (content.text.isBlank()) badRequest("Text must not be empty")
            is MessageContentDto.ImageMessageDto -> if (content.medias.isEmpty()) badRequest("An image message needs media")
            is MessageContentDto.PollMessageDto -> if (content.options.size < 2) badRequest("A poll needs at least two options")
            is MessageContentDto.SystemMessageDto -> badRequest("Clients can't send system messages")
            else -> Unit
        }
    }

    private fun MessageDto.public(urls: MediaUrls): MessageDto = copy(content = urls.content(content))
    private fun ConversationDto.public(urls: MediaUrls): ConversationDto = copy(avatarUrl = urls.toPublicOrNull(avatarUrl))

    /** For `/dev`: [senderId] sends a message as if from their own device. */
    fun sendAs(senderId: String, conversationId: String, content: MessageContentDto, urls: MediaUrls): MessageDto =
        send(senderId, NewMessageRequest(conversationId, Ids.new("dev-batch"), content), urls).originalMessage

    companion object {
        const val MAX_PAGE = 200
    }
}
