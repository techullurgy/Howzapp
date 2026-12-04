package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.json.HttpJson
import com.techullurgy.howzapp.fakeserver.auth.authRoutes
import com.techullurgy.howzapp.fakeserver.chats.chatRoutes
import com.techullurgy.howzapp.fakeserver.core.ApiException
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.ErrorResponse
import com.techullurgy.howzapp.fakeserver.dev.devRoutes
import com.techullurgy.howzapp.fakeserver.media.mediaRoutes
import com.techullurgy.howzapp.fakeserver.realtime.webSocketRoutes
import com.techullurgy.howzapp.fakeserver.status.statusRoutes
import com.techullurgy.howzapp.fakeserver.users.userRoutes
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.autohead.AutoHeadResponse
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.partialcontent.PartialContent
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import kotlin.time.Duration.Companion.seconds

/** Installs the fake backend into this Ktor application (used by `main` and by the tests). */
fun Application.fakeServerModule(config: FakeServerConfig, clock: Clock = Clock.System): FakeServer {
    val server = FakeServer(config, clock, scope = this)

    install(ContentNegotiation) { json(HttpJson) }
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 30.seconds
    }
    install(PartialContent)
    install(AutoHeadResponse)
    if (config.logRequests) {
        install(CallLogging) { level = Level.INFO }
    }
    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respond(cause.status, ErrorResponse(cause.message))
        }
        exception<BadRequestException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.cause?.message ?: cause.message ?: "Bad request"))
        }
        exception<SerializationException> { call, cause ->
            call.respond(HttpStatusCode.BadRequest, ErrorResponse(cause.message ?: "Malformed body"))
        }
        exception<Throwable> { call, cause ->
            if (cause is CancellationException) return@exception // shutting down or the client went away
            LoggerFactory.getLogger("howzapp-fake-server").error("Unhandled error on ${call.request.local.uri}", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse(cause.message ?: cause::class.simpleName.orEmpty()))
        }
    }

    routing {
        authRoutes(server)
        userRoutes(server)
        chatRoutes(server)
        statusRoutes(server)
        mediaRoutes(server)
        webSocketRoutes(server)
        devRoutes(server)
    }
    return server
}
