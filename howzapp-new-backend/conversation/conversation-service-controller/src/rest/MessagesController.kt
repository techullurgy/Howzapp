package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.server.conversation.domain.model.PollOptionEdit
import com.techullurgy.howzapp.common.requests.EditPollRequest
import com.techullurgy.howzapp.common.requests.ClosePollRequest
import com.techullurgy.howzapp.common.requests.DeleteMessageRequest
import com.techullurgy.howzapp.common.requests.EditMessageRequest
import com.techullurgy.howzapp.common.requests.MessageAckRequest
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.MessageReactionRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.PollVoteRequest
import com.techullurgy.howzapp.common.requests.StarMessageRequest
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.common.responses.NewMessageResponse
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.model.MessageId
import com.techullurgy.howzapp.server.conversation.domain.usecase.MessageService
import com.techullurgy.howzapp.server.conversation.domain.usecase.ReceiptService
import com.techullurgy.howzapp.server.conversation.domain.usecase.SyncService
import com.techullurgy.howzapp.server.platform.domain.Actor
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Messages: send, history, receipts, reactions, edit, delete (for everyone / for me), star, polls (vote, close, edit). Changes answer 200 with no body. */
@RestController
@RequestMapping("/api/v1/conversations/messages")
class MessagesController(
    private val messages: MessageService,
    private val receipts: ReceiptService,
    private val sync: SyncService,
) {

    @PostMapping
    suspend fun send(actor: Actor, @RequestBody request: NewMessageRequest): NewMessageResponse {
        val view = messages.send(
            actor = actor,
            conversationId = ConversationId.parse(request.conversationId),
            localBatchId = request.localBatchId,
            content = request.messageContent.toDomain(),
            replyTo = request.replyTo?.let(MessageId::parse),
        )
        return NewMessageResponse(originalMessage = view.toDto(), localBatchId = request.localBatchId)
    }

    @PostMapping("/history")
    suspend fun history(actor: Actor, @RequestBody request: MessageHistoryRequest): MessageHistoryResponse =
        MessageHistoryResponse(
            conversationId = request.conversationId,
            history = sync.history(actor, ConversationId.parse(request.conversationId), request.keySeqNo, request.loadSize).map { it.toDto() },
        )

    @PostMapping("/acks")
    suspend fun ack(actor: Actor, @RequestBody request: MessageAckRequest) =
        receipts.ack(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId), request.type.toDomain())

    @PostMapping("/reactions")
    suspend fun react(actor: Actor, @RequestBody request: MessageReactionRequest) =
        messages.react(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId), request.emoji)

    @PatchMapping
    suspend fun edit(actor: Actor, @RequestBody request: EditMessageRequest) =
        messages.edit(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId), request.text)

    @PostMapping("/delete")
    suspend fun delete(actor: Actor, @RequestBody request: DeleteMessageRequest) =
        messages.delete(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId))

    @PostMapping("/delete-for-me")
    suspend fun deleteForMe(actor: Actor, @RequestBody request: DeleteMessageRequest) =
        messages.deleteForMe(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId))

    @PostMapping("/poll-close")
    suspend fun closePoll(actor: Actor, @RequestBody request: ClosePollRequest) =
        messages.closePoll(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId))

    @PatchMapping("/poll")
    suspend fun editPoll(actor: Actor, @RequestBody request: EditPollRequest) =
        messages.editPoll(
            actor = actor,
            conversationId = ConversationId.parse(request.conversationId),
            messageId = MessageId.parse(request.messageId),
            question = request.question,
            options = request.options.map { PollOptionEdit(it.id, it.title) },
        )

    @PostMapping("/star")
    suspend fun star(actor: Actor, @RequestBody request: StarMessageRequest) =
        messages.star(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId), request.starred)

    @PostMapping("/poll-vote")
    suspend fun votePoll(actor: Actor, @RequestBody request: PollVoteRequest) =
        messages.votePoll(actor, ConversationId.parse(request.conversationId), MessageId.parse(request.messageId), request.optionIds)
}
