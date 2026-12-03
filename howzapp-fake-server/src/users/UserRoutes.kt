package com.techullurgy.howzapp.fakeserver.users

import com.techullurgy.howzapp.common.requests.PresenceQueryRequest
import com.techullurgy.howzapp.common.requests.UpdatePrivacyRequest
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.common.requests.UserQueryRequest
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.common.responses.UserQueryResponse
import com.techullurgy.howzapp.fakeserver.FakeServer
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable

/** Fake-only: `POST /contacts` adds a user by phone or id. */
@Serializable
data class AddContactRequest(val phone: String? = null, val userId: String? = null)

/** `UsersApiRoutes`, `PresenceApiRoutes` and `ProfileApiRoutes` of the client, plus contact CRUD. */
fun Route.userRoutes(server: FakeServer) {
    get("/me") {
        call.respond(server.users.me(server.userId(call), server.urls(call)))
    }
    get("/contacts") {
        call.respond(ContactsResponse(server.users.contacts(server.userId(call), server.urls(call))))
    }
    post("/contacts") {
        val userId = server.userId(call)
        val request = call.receive<AddContactRequest>()
        call.respond(server.users.addContact(userId, request.phone, request.userId, server.urls(call)))
    }
    delete("/contacts/{userId}") {
        server.users.removeContact(server.userId(call), call.parameters["userId"]!!)
        call.respond(HttpStatusCode.OK)
    }
    post("/users/query") {
        val userId = server.userId(call)
        val request = call.receive<UserQueryRequest>()
        call.respond(UserQueryResponse(server.users.query(userId, request.userIds, server.urls(call))))
    }
    post("/presence/query") {
        val userId = server.userId(call)
        val request = call.receive<PresenceQueryRequest>()
        call.respond(PresenceQueryResponse(server.users.presence(userId, request.targetUserIds)))
    }
    patch("/me/profile") {
        val userId = server.userId(call)
        val request = call.receive<UpdateProfileRequest>()
        call.respond(server.users.updateProfile(userId, request, server.urls(call)))
    }
    get("/me/privacy") {
        call.respond(server.users.privacy(server.userId(call)))
    }
    put("/me/privacy") {
        val userId = server.userId(call)
        val request = call.receive<UpdatePrivacyRequest>()
        call.respond(server.users.updatePrivacy(userId, request.settings))
    }
}
