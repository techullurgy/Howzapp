package com.techullurgy.howzapp.fakeserver.status

import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.requests.StatusFeedRequest
import com.techullurgy.howzapp.common.requests.StatusViewRequest
import com.techullurgy.howzapp.common.requests.StatusViewersRequest
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.fakeserver.FakeServer
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/** `StatusApiRoutes` of the client, plus delete (a status-service route the client does not call yet). */
fun Route.statusRoutes(server: FakeServer) = route("/api/v1/status") {
    val statuses = server.statuses

    post("/feed") {
        val userId = server.userId(call)
        val request = call.receive<StatusFeedRequest>()
        call.respond(StatusFeedResponse(statuses.feed(userId, request.sinceTimestamp, server.urls(call))))
    }
    post {
        val userId = server.userId(call)
        val request = call.receive<NewStatusRequest>()
        call.respond(NewStatusResponse(statuses.create(userId, request, server.urls(call))))
    }
    post("/views") {
        val userId = server.userId(call)
        val request = call.receive<StatusViewRequest>()
        statuses.view(userId, request.statusId, request.ownerId, request.viewedAt)
        call.respond(HttpStatusCode.OK)
    }
    post("/viewers") {
        val userId = server.userId(call)
        val request = call.receive<StatusViewersRequest>()
        call.respond(StatusViewersResponse(request.statusId, statuses.viewers(userId, request.statusId)))
    }
    delete("/{statusId}") {
        statuses.delete(server.userId(call), call.parameters["statusId"]!!)
        call.respond(HttpStatusCode.NoContent)
    }
}
