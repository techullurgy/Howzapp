package com.techullurgy.howzapp.fakeserver.chats

import com.techullurgy.howzapp.common.requests.MessageAckRequest
import com.techullurgy.howzapp.common.requests.MessageHistoryRequest
import com.techullurgy.howzapp.common.requests.MessageReactionRequest
import com.techullurgy.howzapp.common.requests.NewMessageRequest
import com.techullurgy.howzapp.common.requests.SyncConversationRequest
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.fakeserver.FakeServer
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/** `ConversationApiRoutes` of the client, plus fake-only conversation and message CRUD. */
fun Route.chatRoutes(server: FakeServer) {
    val chats = server.chats

    route("/api/v1/sync") {
        post("/handshake") {
            call.respond(SyncHandshakeResponse(chats.handshake(server.userId(call))))
        }
        post("/conversation") {
            val userId = server.userId(call)
            val request = call.receive<SyncConversationRequest>()
            call.respond(chats.sync(userId, request.conversationId, request.lastSeqNo, request.loadSize, server.urls(call)))
        }
    }

    route("/api/v1/conversations") {
        // ---- Contract routes ----
        post("/messages/history") {
            val userId = server.userId(call)
            val request = call.receive<MessageHistoryRequest>()
            call.respond(chats.history(userId, request.conversationId, request.keySeqNo, request.loadSize, server.urls(call)))
        }
        post("/messages") {
            val userId = server.userId(call)
            val request = call.receive<NewMessageRequest>()
            call.respond(chats.send(userId, request, server.urls(call)))
        }
        post("/messages/acks") {
            val userId = server.userId(call)
            val request = call.receive<MessageAckRequest>()
            chats.ack(userId, request.conversationId, request.messageId, request.type)
            call.respond(HttpStatusCode.OK)
        }
        post("/messages/reactions") {
            val userId = server.userId(call)
            val request = call.receive<MessageReactionRequest>()
            chats.react(userId, request.conversationId, request.messageId, request.emoji)
            call.respond(HttpStatusCode.OK)
        }

        // ---- Fake-only: messages ----
        patch("/messages") {
            val userId = server.userId(call)
            chats.edit(userId, call.receive<EditMessageRequest>())
            call.respond(HttpStatusCode.OK)
        }
        post("/messages/delete") {
            val userId = server.userId(call)
            val request = call.receive<DeleteMessageRequest>()
            chats.delete(userId, request.conversationId, request.messageId)
            call.respond(HttpStatusCode.OK)
        }
        post("/messages/star") {
            val userId = server.userId(call)
            chats.star(userId, call.receive<StarMessageRequest>())
            call.respond(HttpStatusCode.OK)
        }
        post("/messages/poll-vote") {
            val userId = server.userId(call)
            chats.votePoll(userId, call.receive<PollVoteRequest>())
            call.respond(HttpStatusCode.OK)
        }

        // ---- Fake-only: conversations ----
        get {
            call.respond(ConversationsResponse(chats.conversations(server.userId(call), server.urls(call))))
        }
        get("/{conversationId}") {
            val userId = server.userId(call)
            call.respond(chats.conversation(userId, call.parameters["conversationId"]!!, server.urls(call)))
        }
        post("/direct") {
            val userId = server.userId(call)
            val request = call.receive<CreateDirectConversationRequest>()
            call.respond(chats.createDirect(userId, request.userId, server.urls(call)))
        }
        post("/group") {
            val userId = server.userId(call)
            val request = call.receive<CreateGroupRequest>()
            call.respond(HttpStatusCode.Created, chats.createGroup(userId, request, server.urls(call)))
        }
        patch("/{conversationId}") {
            val userId = server.userId(call)
            val request = call.receive<UpdateGroupRequest>()
            call.respond(chats.updateGroup(userId, call.parameters["conversationId"]!!, request, server.urls(call)))
        }
        post("/{conversationId}/participants") {
            val userId = server.userId(call)
            val request = call.receive<AddParticipantRequest>()
            chats.addParticipant(userId, call.parameters["conversationId"]!!, request.userId)
            call.respond(HttpStatusCode.OK)
        }
        delete("/{conversationId}/participants/{userId}") {
            val userId = server.userId(call)
            chats.removeParticipant(userId, call.parameters["conversationId"]!!, call.parameters["userId"]!!)
            call.respond(HttpStatusCode.OK)
        }
        post("/{conversationId}/admins/{userId}") {
            val userId = server.userId(call)
            chats.setAdmin(userId, call.parameters["conversationId"]!!, call.parameters["userId"]!!, admin = true)
            call.respond(HttpStatusCode.OK)
        }
        delete("/{conversationId}/admins/{userId}") {
            val userId = server.userId(call)
            chats.setAdmin(userId, call.parameters["conversationId"]!!, call.parameters["userId"]!!, admin = false)
            call.respond(HttpStatusCode.OK)
        }
    }
}
