package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.fakeserver.media.MediaLibrary
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import org.slf4j.LoggerFactory

fun main() {
    val config = FakeServerConfig.fromEnvironment()
    val log = LoggerFactory.getLogger("howzapp-fake-server")
    embeddedServer(Netty, port = config.port, host = config.host) {
        val server = fakeServerModule(config)
        val missing = server.media.samples().values.sumOf { it.size } == 0
        log.info(
            """
            |
            |  Howzapp fake server on http://${config.host}:${config.port}  (websocket: /ws)
            |  Home: ${config.home}
            |  Sample media: ${if (missing) "none found yet; add files to ${MediaLibrary.SAMPLE_FOLDERS}" else server.media.samples()}
            |  Sign in: ${SeedData.DEMO_PHONE} (demo user Alex) or any E.164 number, code ${config.signInCode}
            |  Dev panel: GET /dev   (Android emulator: http://10.0.2.2:${config.port})
            """.trimMargin()
        )
    }.start(wait = true)
}
