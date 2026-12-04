package com.techullurgy.howzapp.fakeserver

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.runBlocking
import java.net.Socket
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** Boots the real Netty engine (as `main` does) and talks raw HTTP to it. */
class NettyServerTest {

    @Test
    fun `websocket upgrade needs a valid bearer token`() {
        val home = Files.createTempDirectory("howzapp-fake-netty")
        val engine = embeddedServer(Netty, port = 0, host = "127.0.0.1") {
            fakeServerModule(FakeServerConfig(home = home, port = 0, simulatePeers = false, logRequests = false))
        }.start(wait = false)
        try {
            val port = runBlocking { engine.engine.resolvedConnectors().first().port }
            assertEquals(401, upgradeStatus(port, token = null))
            assertEquals(401, upgradeStatus(port, token = "not-a-token"))
            assertEquals(101, upgradeStatus(port, token = "dev-u-alex"))
        } finally {
            engine.stop(gracePeriodMillis = 200, timeoutMillis = 2_000)
        }
    }

    private fun upgradeStatus(port: Int, token: String?): Int = Socket("127.0.0.1", port).use { socket ->
        val request = buildString {
            append("GET /ws HTTP/1.1\r\n")
            append("Host: 127.0.0.1:$port\r\n")
            append("Connection: Upgrade\r\n")
            append("Upgrade: websocket\r\n")
            append("Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n")
            append("Sec-WebSocket-Version: 13\r\n")
            token?.let { append("Authorization: Bearer $it\r\n") }
            append("\r\n")
        }
        socket.getOutputStream().apply { write(request.toByteArray()); flush() }
        val statusLine = socket.getInputStream().bufferedReader().readLine()
        statusLine.split(" ")[1].toInt()
    }
}
