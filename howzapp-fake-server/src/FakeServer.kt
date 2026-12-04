package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.fakeserver.auth.AuthService
import com.techullurgy.howzapp.fakeserver.chats.ChatService
import com.techullurgy.howzapp.fakeserver.core.Clock
import com.techullurgy.howzapp.fakeserver.core.MediaUrls
import com.techullurgy.howzapp.fakeserver.core.unauthorized
import com.techullurgy.howzapp.fakeserver.media.MediaLibrary
import com.techullurgy.howzapp.fakeserver.realtime.ConnectionHub
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import com.techullurgy.howzapp.fakeserver.simulation.PeerSimulator
import com.techullurgy.howzapp.fakeserver.status.StatusService
import com.techullurgy.howzapp.fakeserver.store.FakeStore
import com.techullurgy.howzapp.fakeserver.users.UserService
import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin
import io.ktor.server.request.host
import io.ktor.server.request.port
import kotlinx.coroutines.CoroutineScope

/** The fake backend's object graph; [scope] runs the peer simulation (the Ktor application). */
class FakeServer(
    val config: FakeServerConfig,
    val clock: Clock,
    scope: CoroutineScope,
) {
    val media = MediaLibrary(config.home)
    val seed = SeedData(media)
    val store = FakeStore { seed.build(clock.now()) }
    val hub = ConnectionHub()
    val users = UserService(store, hub, clock)
    val auth = AuthService(store, hub, clock, config, seed)
    val chats = ChatService(store, hub, clock)
    val statuses = StatusService(store, hub, clock)
    val simulator = PeerSimulator(scope, store, hub, chats, statuses, users, clock, config).also {
        chats.addListener(it)
        statuses.addListener(it)
    }

    /** Media urls as the caller can reach them: [FakeServerConfig.publicBaseUrl], else the request's own host. */
    fun urls(call: ApplicationCall): MediaUrls = MediaUrls(config.publicBaseUrl ?: call.baseUrl())

    /** The signed-in user (`Authorization: Bearer <token>`, or `?token=` for websockets), or 401. */
    fun userId(call: ApplicationCall): String = optionalUserId(call) ?: unauthorized()

    fun optionalUserId(call: ApplicationCall): String? {
        val header = call.request.headers[HttpHeaders.Authorization]
        val token = header?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }?.substring(7)?.trim()
            ?: call.request.queryParameters["token"]
        return token?.let(auth::authenticate)
    }

    private fun ApplicationCall.baseUrl(): String {
        val scheme = request.origin.scheme
        val port = request.port()
        val defaultPort = (scheme == "http" && port == 80) || (scheme == "https" && port == 443)
        return "$scheme://${request.host()}${if (defaultPort) "" else ":$port"}"
    }
}
