package com.techullurgy.howzapp.fakeserver.dev

import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.requests.MessageAckTypeDto
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.fakeserver.FakeServer
import com.techullurgy.howzapp.fakeserver.core.Ids
import com.techullurgy.howzapp.fakeserver.core.badRequest
import com.techullurgy.howzapp.fakeserver.media.MediaLibrary
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable

@Serializable
data class DevOverview(
    val signIn: String,
    val devTokens: String,
    val users: List<DevUser>,
    val conversations: List<DevConversation>,
    val connectedUsers: List<String>,
    val sampleMedia: Map<String, List<String>>,
    val routes: List<String>,
)

@Serializable
data class DevUser(
    val userId: String,
    val phone: String,
    val displayName: String?,
    val simulated: Boolean,
    val online: Boolean,
    val contacts: List<String>,
)

@Serializable
data class DevConversation(
    val conversationId: String,
    val type: String,
    val title: String?,
    val participants: List<String>,
    val messages: Int,
)

@Serializable
data class DevPresenceRequest(val online: Boolean)

/** Send a message as [senderId]: [text], a sample file name, or a full [content]. */
@Serializable
data class DevMessageRequest(
    val conversationId: String,
    val senderId: String,
    val text: String? = null,
    val sampleImage: String? = null,
    val sampleVideo: String? = null,
    val sampleVoice: String? = null,
    val caption: String? = null,
    val content: MessageContentDto? = null,
)

@Serializable
data class DevStatusRequest(
    val userId: String,
    val text: String? = null,
    val backgroundColor: Long = 0xFF7B1FA2,
    val sampleImage: String? = null,
    val sampleVideo: String? = null,
    val sampleAudio: String? = null,
    val caption: String? = null,
)

/** Acknowledge [messageId] as recipient [userId]. */
@Serializable
data class DevAckRequest(
    val userId: String,
    val conversationId: String,
    val messageId: String,
    val type: MessageAckTypeDto,
)

/**
 * Unauthenticated control panel to put the app into any state by hand: other users' presence, profile changes,
 * incoming messages and statuses, receipts, raw websocket events, and a reset back to the seed.
 */
fun Route.devRoutes(server: FakeServer) = route("/dev") {
    get {
        val overview = server.store.tx {
            DevOverview(
                signIn = "POST /auth/code/request then /auth/code/verify with code ${server.config.signInCode} " +
                    "(demo user: ${SeedData.DEMO_PHONE}; 000000 → expired, 999999 → too many attempts)",
                devTokens = if (server.config.allowDevTokens) "Authorization: Bearer dev-<userId> works for every route" else "disabled",
                users = users.values.map {
                    DevUser(it.userId, it.phone, it.displayName, it.simulated, server.users.isOnline(it), it.contacts.toList())
                },
                conversations = conversations.values.map {
                    DevConversation(it.conversationId, it.type.name, it.title, it.participants.toList(), it.messages.size)
                },
                connectedUsers = server.hub.connectedUsers().sorted(),
                sampleMedia = server.media.samples(),
                routes = DEV_ROUTES,
            )
        }
        call.respond(overview)
    }

    post("/reset") {
        server.store.reset()
        server.hub.connectedUsers().forEach { userId ->
            server.hub.send(userId, ChatServerEvents.SyncTrigger)
            server.hub.send(userId, StatusServerEvents.SyncTrigger)
            server.hub.send(userId, UserServerEvents.ContactsSyncTrigger)
        }
        call.respond(HttpStatusCode.OK)
    }

    get("/token/{userId}") {
        call.respond(server.auth.issueSession(call.parameters["userId"]!!))
    }

    post("/users/{userId}/presence") {
        val request = call.receive<DevPresenceRequest>()
        server.users.setForcedOnline(call.parameters["userId"]!!, request.online)
        call.respond(HttpStatusCode.OK)
    }

    patch("/users/{userId}/profile") {
        val request = call.receive<UpdateProfileRequest>()
        call.respond(server.users.updateProfile(call.parameters["userId"]!!, request, server.urls(call)))
    }

    post("/messages") {
        val request = call.receive<DevMessageRequest>()
        val media = server.media
        val content = request.content
            ?: request.text?.let { MessageContentDto.TextMessageDto(it) }
            ?: request.sampleImage?.let {
                MessageContentDto.ImageMessageDto(listOf(media.sampleMedia(it, "image/jpeg")), request.caption)
            }
            ?: request.sampleVideo?.let { MessageContentDto.VideoMessageDto(media.sampleMedia(it, "video/mp4"), request.caption, 15) }
            ?: request.sampleVoice?.let {
                MessageContentDto.VoiceMessageDto(media.sampleMedia(it, "audio/mpeg"), 10, List(40) { i -> 20 + (i * 23) % 80 })
            }
            ?: badRequest("Give text, sampleImage, sampleVideo, sampleVoice or content")
        call.respond(server.chats.sendAs(request.senderId, request.conversationId, content, server.urls(call)))
    }

    post("/acks") {
        val request = call.receive<DevAckRequest>()
        server.chats.ack(request.userId, request.conversationId, request.messageId, request.type)
        call.respond(HttpStatusCode.OK)
    }

    post("/statuses") {
        val request = call.receive<DevStatusRequest>()
        val media = server.media
        val content = request.sampleImage?.let { StatusContentDto.ImageStatusDto(media.sampleMedia(it, "image/jpeg"), request.caption) }
            ?: request.sampleVideo?.let { StatusContentDto.VideoStatusDto(media.sampleMedia(it, "video/mp4"), 15, request.caption) }
            ?: request.sampleAudio?.let { StatusContentDto.AudioStatusDto(media.sampleMedia(it, "audio/mpeg"), 15) }
            ?: request.text?.let { StatusContentDto.TextStatusDto(it, request.backgroundColor) }
            ?: badRequest("Give text, sampleImage, sampleVideo or sampleAudio")
        call.respond(server.statuses.create(request.userId, NewStatusRequest(Ids.new("dev-batch"), content), server.urls(call)))
    }

    /** Pushes any server event (JSON with its `type`) to [userId]'s connected devices. */
    post("/events/{userId}") {
        val event = runCatching { WebSocketJson.decodeFromString<ServerToClient>(call.receiveText()) }
            .getOrElse { badRequest("Not a server event: ${it.message}") }
        server.hub.send(call.parameters["userId"]!!, event)
        call.respond(HttpStatusCode.OK)
    }
}

private val DEV_ROUTES = listOf(
    "GET  /dev                              this overview",
    "POST /dev/reset                        back to the seed (sessions of seeded users survive)",
    "GET  /dev/token/{userId}               AuthResponse for any user, no code needed",
    "POST /dev/users/{userId}/presence      {\"online\": true|false}",
    "PATCH /dev/users/{userId}/profile      UpdateProfileRequest as that user (→ user.updated)",
    "POST /dev/messages                     {conversationId, senderId, text | sampleImage | sampleVideo | sampleVoice | content}",
    "POST /dev/acks                         {userId, conversationId, messageId, type: DELIVERED|READ}",
    "POST /dev/statuses                     {userId, text | sampleImage | sampleVideo | sampleAudio, caption?}",
    "POST /dev/events/{userId}              raw server event, e.g. {\"type\":\"chat.read_receipt_required\",...}",
    "Sample files: ${MediaLibrary.SAMPLE_FOLDERS} → /media/<name>; uploads → uploaded/ → /media/<uploadId>",
)
