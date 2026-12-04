package com.techullurgy.howzapp.server.auth.controller.rest

import com.techullurgy.howzapp.common.requests.LogoutRequest
import com.techullurgy.howzapp.common.requests.RefreshTokenRequest
import com.techullurgy.howzapp.common.requests.SignInCodeRequest
import com.techullurgy.howzapp.common.requests.VerifySignInCodeRequest
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.usecase.SessionService
import com.techullurgy.howzapp.server.auth.domain.usecase.SignInService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

/**
 * Public sign-in and session routes (no bearer token; the client's `AuthApiRoutes` and `AuthRoutes.REFRESH`).
 * Errors: 400 invalid phone, 401 wrong code / rejected refresh token, 410 expired code, 429 too many attempts or
 * resend too soon (bodies are `ApiProblem`s).
 */
@RestController
@RequestMapping("/auth")
class AuthController(
    private val signIn: SignInService,
    private val sessions: SessionService,
) {

    @PostMapping("/code/request")
    suspend fun requestCode(@RequestBody request: SignInCodeRequest): SignInCodeResponse {
        val resendAfter = signIn.requestCode(PhoneNumber.of(request.phone))
        return SignInCodeResponse(resendAfterSeconds = resendAfter.toSeconds().toInt())
    }

    @PostMapping("/code/verify")
    suspend fun verifyCode(@RequestBody request: VerifySignInCodeRequest): AuthResponse =
        signIn.verifyCode(PhoneNumber.of(request.phone), request.code).toResponse()

    @PostMapping("/refresh")
    suspend fun refresh(@RequestBody request: RefreshTokenRequest): AuthResponse =
        sessions.refresh(request.refreshToken).toResponse()

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    suspend fun logout(@RequestBody request: LogoutRequest) {
        sessions.logout(request.refreshToken)
    }
}
