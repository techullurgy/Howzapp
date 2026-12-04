package com.techullurgy.howzapp.server.conversation.controller.rest

import com.techullurgy.howzapp.common.requests.SyncConversationRequest
import com.techullurgy.howzapp.common.responses.SyncConversationResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.server.conversation.domain.model.ConversationId
import com.techullurgy.howzapp.server.conversation.domain.usecase.SyncService
import com.techullurgy.howzapp.server.platform.domain.Actor
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** Catch-up sync (the client's `ConversationApiRoutes` sync routes). */
@RestController
@RequestMapping("/api/v1/sync")
class SyncController(private val sync: SyncService) {

    /** Every conversation of the caller; the client syncs each from its own last seqNo. */
    @PostMapping("/handshake")
    suspend fun handshake(actor: Actor): SyncHandshakeResponse = SyncHandshakeResponse(sync.handshake(actor).map { it.value })

    @PostMapping("/conversation")
    suspend fun conversation(actor: Actor, @RequestBody request: SyncConversationRequest): SyncConversationResponse {
        val page = sync.sync(actor, ConversationId.parse(request.conversationId), request.lastSeqNo, request.loadSize)
        return SyncConversationResponse(
            conversationId = page.conversationId.value,
            messages = page.messages.map { it.toDto() },
            pendingSyncDto = page.pendingAcks.map { it.toDto() },
        )
    }
}
