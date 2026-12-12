package com.techullurgy.howzapp.server.realtime.controller.ws

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.domain.model.ClientSession
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel

/** A websocket connection as the domain sees it: a bounded queue of outgoing frames and a close request. */
internal class WebSocketClientSession(
    override val id: ConnectionId,
    override val userId: UserId,
    queueSize: Int,
) : ClientSession {
    val outgoing = Channel<String>(queueSize)
    val closeRequest = CompletableDeferred<CloseReason>()

    override fun offer(payload: String): Boolean = !closeRequest.isCompleted && outgoing.trySend(payload).isSuccess

    override fun close(reason: CloseReason) {
        closeRequest.complete(reason)
    }
}
