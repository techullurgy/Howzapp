package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.common.dto.ConversationDto
import com.techullurgy.howzapp.common.requests.AddParticipantRequest
import com.techullurgy.howzapp.common.requests.CreateDirectConversationRequest
import com.techullurgy.howzapp.common.requests.CreateGroupRequest
import com.techullurgy.howzapp.common.requests.UpdateGroupRequest
import com.techullurgy.howzapp.common.responses.ConversationsResponse
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.usecase.ConversationService
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/** Conversation details, direct chats and group management. */
@RestController
@RequestMapping("/api/v1/conversations")
class ConversationsController(private val conversations: ConversationService) {

    @GetMapping
    suspend fun list(actor: Actor): ConversationsResponse = ConversationsResponse(conversations.list(actor).map { it.toDto() })

    @GetMapping("/{conversationId}")
    suspend fun get(actor: Actor, @PathVariable conversationId: String): ConversationDto =
        conversations.get(actor, ConversationId.parse(conversationId)).toDto()

    @PostMapping("/direct")
    suspend fun direct(actor: Actor, @RequestBody request: CreateDirectConversationRequest): ConversationDto =
        conversations.createDirect(actor, UserId.parse(request.userId)).toDto()

    @PostMapping("/group")
    @ResponseStatus(HttpStatus.CREATED)
    suspend fun group(actor: Actor, @RequestBody request: CreateGroupRequest): ConversationDto =
        conversations.createGroup(actor, request.title, request.participantIds.map(UserId::parse), request.avatarUrl).toDto()

    @PatchMapping("/{conversationId}")
    suspend fun update(actor: Actor, @PathVariable conversationId: String, @RequestBody request: UpdateGroupRequest): ConversationDto =
        conversations.updateGroup(actor, ConversationId.parse(conversationId), request.title, request.avatarUrl).toDto()

    @PostMapping("/{conversationId}/participants")
    suspend fun addParticipant(actor: Actor, @PathVariable conversationId: String, @RequestBody request: AddParticipantRequest) =
        conversations.addParticipant(actor, ConversationId.parse(conversationId), UserId.parse(request.userId))

    /** An admin removes a member, or a member removes themselves (leaves). */
    @DeleteMapping("/{conversationId}/participants/{userId}")
    suspend fun removeParticipant(actor: Actor, @PathVariable conversationId: String, @PathVariable userId: String) =
        conversations.removeParticipant(actor, ConversationId.parse(conversationId), UserId.parse(userId))

    @PostMapping("/{conversationId}/admins/{userId}")
    suspend fun promote(actor: Actor, @PathVariable conversationId: String, @PathVariable userId: String) =
        conversations.setAdmin(actor, ConversationId.parse(conversationId), UserId.parse(userId), admin = true)

    @DeleteMapping("/{conversationId}/admins/{userId}")
    suspend fun demote(actor: Actor, @PathVariable conversationId: String, @PathVariable userId: String) =
        conversations.setAdmin(actor, ConversationId.parse(conversationId), UserId.parse(userId), admin = false)
}
