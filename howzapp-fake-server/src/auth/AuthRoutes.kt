package com.techullurgy.howzapp.fakeserver.auth

import com.techullurgy.howzapp.common.requests.LogoutRequest
import com.techullurgy.howzapp.common.requests.RefreshTokenRequest
import com.techullurgy.howzapp.common.requests.SignInCodeRequest
import com.techullurgy.howzapp.common.requests.VerifySignInCodeRequest
import com.techullurgy.howzapp.fakeserver.FakeServer
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/** Public routes (no bearer token): `AuthApiRoutes` and `AuthRoutes.REFRESH` of the client. */
fun Route.authRoutes(server: FakeServer) = route("/auth") {
    post("/code/request") {
        val request = call.receive<SignInCodeRequest>()
        call.respond(server.auth.requestCode(request.phone))
    }
    post("/code/verify") {
        val request = call.receive<VerifySignInCodeRequest>()
        call.respond(server.auth.verifyCode(request.phone, request.code))
    }
    post("/refresh") {
        val request = call.receive<RefreshTokenRequest>()
        call.respond(server.auth.refresh(request.refreshToken))
    }
    post("/logout") {
        val request = call.receive<LogoutRequest>()
        server.auth.logout(request.refreshToken)
        call.respond(HttpStatusCode.OK)
    }
}
