package com.techullurgy.howzapp.server.realtime.controller.ws

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.realtime.controller.ws.RealtimeWebSocketHandler.Companion.toCloseStatus
import com.techullurgy.howzapp.server.realtime.domain.model.CloseReason
import com.techullurgy.howzapp.server.realtime.domain.model.ConnectionId
import org.junit.jupiter.api.Test
import org.springframework.web.reactive.socket.CloseStatus
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WebSocketClientSessionTest {
    @Test
    fun `the queue is bounded and a closed session takes nothing`() {
        val session = WebSocketClientSession(ConnectionId("c1"), UserId("ann"), queueSize = 2)

        assertTrue(session.offer("one"))
        assertTrue(session.offer("two"))
        assertFalse(session.offer("three"), "full")

        session.outgoing.tryReceive()
        session.close(CloseReason.TOO_SLOW)
        session.close(CloseReason.SHUTTING_DOWN)
        assertFalse(session.offer("four"), "closed")
        assertEquals(CloseReason.TOO_SLOW, session.closeRequest.getCompleted(), "the first reason wins")
    }

    @Test
    fun `close reasons map to websocket close codes`() {
        assertEquals(1013, CloseReason.TOO_SLOW.toCloseStatus().code)
        assertEquals(4001, CloseReason.TOKEN_EXPIRED.toCloseStatus().code)
        assertEquals(CloseStatus.GOING_AWAY, CloseReason.SHUTTING_DOWN.toCloseStatus())
    }
}
