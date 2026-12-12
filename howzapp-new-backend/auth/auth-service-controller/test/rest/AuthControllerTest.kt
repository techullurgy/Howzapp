package com.techullurgy.howzapp.server.auth.controller.rest

import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.server.auth.domain.InvalidRefreshToken
import com.techullurgy.howzapp.server.auth.domain.SignInCodeExpired
import com.techullurgy.howzapp.server.auth.domain.TooManyCodeAttempts
import com.techullurgy.howzapp.server.auth.domain.WrongSignInCode
import com.techullurgy.howzapp.server.auth.domain.model.PhoneNumber
import com.techullurgy.howzapp.server.auth.domain.model.Session
import com.techullurgy.howzapp.server.auth.domain.usecase.SessionService
import com.techullurgy.howzapp.server.auth.domain.usecase.SignInService
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.time.Duration
import kotlin.test.assertEquals

class AuthControllerTest {
    private val signIn = mockk<SignInService>()
    private val sessions = mockk<SessionService>(relaxUnitFun = true)
    private val client = WebTestClient.bindToController(AuthController(signIn, sessions))
        .controllerAdvice(ApiExceptionHandler())
        .build()

    private val phone = PhoneNumber.of("+15550000001")
    private val session = Session(UserId("u1"), "access", "refresh", isNewUser = true)

    private fun post(path: String, json: String) =
        client.post().uri(path).contentType(MediaType.APPLICATION_JSON).bodyValue(json).exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus): T =
        Json.decodeFromString(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    @Test
    fun `requesting a code returns the resend delay`() {
        coEvery { signIn.requestCode(phone) } returns Duration.ofSeconds(30)

        val response = post("/auth/code/request", """{"phone":"+15550000001"}""").body<SignInCodeResponse>(HttpStatus.OK)

        assertEquals(SignInCodeResponse(30), response)
    }

    @Test
    fun `an invalid phone is a 400 without calling the use case`() {
        val problem = post("/auth/code/request", """{"phone":"12345"}""").body<ApiProblem>(HttpStatus.BAD_REQUEST)

        assertEquals("auth.phone_invalid", problem.code)
        coVerify(exactly = 0) { signIn.requestCode(any()) }
    }

    @Test
    fun `a missing field is a 400`() {
        post("/auth/code/request", "{}").expectStatus().isBadRequest
    }

    @Test
    fun `verifying returns the session`() {
        coEvery { signIn.verifyCode(phone, "123456") } returns session

        val response = post("/auth/code/verify", """{"phone":"+15550000001","code":"123456"}""").body<AuthResponse>(HttpStatus.OK)

        assertEquals(AuthResponse("u1", "access", "refresh", isNewUser = true), response)
    }

    @Test
    fun `sign-in failures map to the statuses the app expects`() {
        coEvery { signIn.verifyCode(phone, "1") } throws WrongSignInCode()
        coEvery { signIn.verifyCode(phone, "2") } throws SignInCodeExpired()
        coEvery { signIn.verifyCode(phone, "3") } throws TooManyCodeAttempts()

        post("/auth/code/verify", """{"phone":"+15550000001","code":"1"}""").expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
        post("/auth/code/verify", """{"phone":"+15550000001","code":"2"}""").expectStatus().isEqualTo(HttpStatus.GONE)
        post("/auth/code/verify", """{"phone":"+15550000001","code":"3"}""").expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
    }

    @Test
    fun `refresh returns the rotated session or 401`() {
        coEvery { sessions.refresh("good") } returns session.copy(isNewUser = false)
        coEvery { sessions.refresh("bad") } throws InvalidRefreshToken()

        val response = post("/auth/refresh", """{"refreshToken":"good"}""").body<AuthResponse>(HttpStatus.OK)
        assertEquals("refresh", response.refreshToken)
        post("/auth/refresh", """{"refreshToken":"bad"}""").expectStatus().isUnauthorized
    }

    @Test
    fun `logout answers 204`() {
        post("/auth/logout", """{"refreshToken":"r"}""").expectStatus().isNoContent

        coVerify { sessions.logout("r") }
    }
}
