package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.common.json.WebSocketJson
import com.techullurgy.howzapp.common.websocket.ServerToClient
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.withTimeout
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.time.Duration.Companion.seconds

/** A fake server on a temp home with one real sample image (`test-images/message_pic_1.png`, 4x3). */
fun fakeServerTest(
    simulatePeers: Boolean = false,
    clock: com.techullurgy.howzapp.fakeserver.core.Clock = com.techullurgy.howzapp.fakeserver.core.Clock.System,
    block: suspend ApplicationTestBuilder.(server: FakeServer, client: HttpClient) -> Unit,
) = testApplication {
    val home = createHome()
    lateinit var server: FakeServer
    application {
        server = fakeServerModule(
            FakeServerConfig(home = home, simulatePeers = simulatePeers, peerDelayMillis = 30, logRequests = false),
            clock,
        )
    }
    startApplication()
    val client = createClient {
        install(ContentNegotiation) { json(HttpJson) }
        install(WebSockets)
    }
    block(server, client)
}

private fun createHome(): Path {
    val home = Files.createTempDirectory("howzapp-fake-home")
    val images = Files.createDirectories(home.resolve("test-images"))
    ImageIO.write(BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), "png", images.resolve("message_pic_1.png").toFile())
    return home
}

const val ALEX = "dev-u-alex"
const val MAYA = "dev-u-maya"

suspend inline fun <reified T> HttpClient.postJson(url: String, token: String?, body: T, crossinline block: HttpRequestBuilder.() -> Unit = {}): HttpResponse =
    post(url) {
        token?.let { bearerAuth(it) }
        contentType(ContentType.Application.Json)
        setBody(body)
        block()
    }

/** The next server event that is a [T], skipping others. */
suspend inline fun <reified T : ServerToClient> DefaultClientWebSocketSession.awaitEvent(
    noinline predicate: (T) -> Boolean = { true },
): T = withTimeout(5.seconds) {
    while (true) {
        val frame = incoming.receive()
        if (frame !is Frame.Text) continue
        val event = WebSocketJson.decodeFromString<ServerToClient>(frame.readText())
        if (event is T && predicate(event)) return@withTimeout event
    }
    @Suppress("UNREACHABLE_CODE")
    error("unreachable")
}
