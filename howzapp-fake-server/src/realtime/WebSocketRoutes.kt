package com.techullurgy.howzapp.fakeserver.realtime

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.fakeserver.FakeServer
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.application.install
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory

/**
 * `/ws`: authenticated with `Authorization: Bearer <token>` on the upgrade request (or `?token=`), answered with
 * 401 before the upgrade otherwise. Server events are JSON with a `type` discriminator ([WebSocketJson]).
 *
 * On connect the user comes online (`presence.changed` to their audience), and gets `chat.sync_trigger`,
 * `status.sync_trigger` and a `chat.delivery_receipt_required` for every message they fetched but never acknowledged.
 * The last connection closing takes them offline. Client → server frames are logged (the contract has none yet).
 */
fun Route.webSocketRoutes(server: FakeServer) = route("/ws") {
    val log = LoggerFactory.getLogger("WebSocket")

    install(createRouteScopedPlugin("WebSocketAuth") {
        onCall { call ->
            if (server.optionalUserId(call) == null) call.respond(HttpStatusCode.Unauthorized)
        }
    })

    webSocket {
        val userId = server.optionalUserId(call)
            ?: return@webSocket close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Unauthorized"))
        val connection = ConnectionHub.Connection(userId, server.urls(call))
        val firstConnection = server.hub.register(connection)
        log.info("{} connected ({} connections open)", userId, server.hub.connectedUsers().size)

        val sender = launch {
            for (event in connection.outgoing) {
                send(Frame.Text(WebSocketJson.encodeToString<ServerToClient>(event)))
            }
        }
        try {
            if (firstConnection) server.users.presenceChanged(userId)
            server.hub.dispatch(
                listOf(Delivery(userId, ChatServerEvents.SyncTrigger), Delivery(userId, StatusServerEvents.SyncTrigger)) +
                    server.chats.receiptsRequiredOnConnect(userId)
            )
            for (frame in incoming) {
                if (frame is Frame.Text) log.info("{} sent {}", userId, frame.readText())
            }
        } finally {
            sender.cancel()
            if (server.hub.unregister(connection)) server.users.presenceChanged(userId)
            log.info("{} disconnected", userId)
        }
    }
}
