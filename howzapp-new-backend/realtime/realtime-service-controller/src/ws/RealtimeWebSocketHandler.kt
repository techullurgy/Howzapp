package com.techullurgy.howzapp.server.realtime.controller.ws

import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ChatServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.controller.RealtimeProperties
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import com.techullurgy.howzapp.server.realtime.domain.usecase.ConnectionService
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactor.asFlux
import kotlinx.coroutines.reactor.awaitSingleOrNull
import kotlinx.coroutines.reactor.mono
import kotlinx.coroutines.withContext
import kotlinx.serialization.serializer
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component
import org.springframework.web.reactive.socket.CloseStatus
import org.springframework.web.reactive.socket.WebSocketHandler
import org.springframework.web.reactive.socket.WebSocketMessage
import org.springframework.web.reactive.socket.WebSocketSession
import reactor.core.publisher.Mono
import java.time.Duration
import kotlin.time.toKotlinDuration

/**
 * `/ws`: one connection per device. The upgrade request is authenticated by the security filter chain (bearer token,
 * 401 otherwise); the token's subject is the user. Server events are text frames in the app's websocket format.
 *
 * On connect the device gets `chat.sync_trigger` and `status.sync_trigger` (it may have missed events while away).
 * The server pings every [RealtimeProperties.pingInterval] and closes the connection when the access token expires
 * (close code 4001; the client reconnects with a fresh token), when the device can't keep up (1013) or when the
 * instance stops (1001). The contract has no client → server events yet; incoming frames are ignored.
 */
@Component
class RealtimeWebSocketHandler(
    private val connections: ConnectionService,
    private val properties: RealtimeProperties,
    private val ids: IdGenerator,
    private val clock: Clock,
) : WebSocketHandler {

    override fun handle(session: WebSocketSession): Mono<Void> = mono {
        val token = session.handshakeInfo.principal.awaitSingleOrNull() as? JwtAuthenticationToken
        if (token == null || !token.isAuthenticated) {
            session.close(CloseStatus.POLICY_VIOLATION).awaitSingleOrNull()
            return@mono null
        }
        val client = WebSocketClientSession(ConnectionId(ids.newId()), UserId.parse(token.name), properties.sendQueueSize)
        connections.connected(client)
        try {
            GREETING.forEach(client::offer)
            serve(session, client, token.token.expiresAt?.let { Duration.between(clock.now(), it) })
        } finally {
            withContext(NonCancellable) { connections.disconnected(client) }
        }
        null
    }

    private suspend fun serve(session: WebSocketSession, client: WebSocketClientSession, tokenValidFor: Duration?) = coroutineScope {
        launch {
            val frames = merge(client.outgoing.receiveAsFlow().map(session::textMessage), pings(session))
            session.send(frames.asFlux()).awaitSingleOrNull()
        }
        launch {
            val reason = client.closeRequest.await()
            session.close(reason.toCloseStatus()).awaitSingleOrNull()
        }
        if (tokenValidFor != null) {
            launch {
                delay(tokenValidFor.toKotlinDuration())
                client.close(CloseReason.TOKEN_EXPIRED)
            }
        }
        // Ends when the client or the server closes the connection (or it breaks).
        session.receive().asFlow().collect { }
        coroutineContext.cancelChildren()
    }

    private fun pings(session: WebSocketSession): Flow<WebSocketMessage> = flow {
        while (true) {
            delay(properties.pingInterval.toKotlinDuration())
            emit(session.pingMessage { it.wrap(ByteArray(0)) })
        }
    }

    companion object {
        /** Close code for an expired access token (4000–4999 is for applications). */
        const val TOKEN_EXPIRED_CODE = 4001

        private val GREETING: List<String> = listOf(ChatServerEvents.SyncTrigger, StatusServerEvents.SyncTrigger)
            .map { WebSocketJson.encodeToString(WebSocketJson.serializersModule.serializer<ServerToClient>(), it) }

        internal fun CloseReason.toCloseStatus(): CloseStatus = when (this) {
            CloseReason.TOO_SLOW -> CloseStatus.SERVICE_OVERLOAD.withReason("too slow")
            CloseReason.TOKEN_EXPIRED -> CloseStatus(TOKEN_EXPIRED_CODE, "token expired")
            CloseReason.SHUTTING_DOWN -> CloseStatus.GOING_AWAY
        }
    }
}
