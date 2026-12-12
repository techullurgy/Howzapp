package com.techullurgy.howzapp.base.network.http

import com.techullurgy.howzapp.common.requests.RefreshTokenRequest
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KtorAuthConfigurerTest {

    private val json = Json { ignoreUnknownKeys = true }

    private class FakeSession(initial: AuthInfo?) : UserSessionPreferences {
        val state = MutableStateFlow(initial)
        override fun observeAuthInfo(): Flow<AuthInfo?> = state
        override suspend fun setAuthInfo(authInfo: AuthInfo?) {
            state.value = authInfo
        }
        override fun observeProfileSetupPending(): Flow<Boolean> = MutableStateFlow(false)
        override suspend fun setProfileSetupPending(pending: Boolean) = Unit
    }

    /** What the fake server saw: the Authorization header of each API call, and each refresh body. */
    private class Server {
        val apiAuthHeaders = mutableListOf<String?>()
        val refreshBodies = mutableListOf<RefreshTokenRequest>()
    }

    private fun client(
        session: UserSessionPreferences,
        server: Server,
        validAccessToken: () -> String,
        onRefresh: suspend MockRequestHandleScope.(RefreshTokenRequest) -> HttpResponseData,
    ): HttpClient {
        val engine = MockEngine { request: HttpRequestData ->
            if (request.url.encodedPath == AuthRoutes.REFRESH) {
                val body = json.decodeFromString<RefreshTokenRequest>(request.body.toByteArray().decodeToString())
                server.refreshBodies += body
                onRefresh(body)
            } else {
                val header = request.headers[HttpHeaders.Authorization]
                server.apiAuthHeaders += header
                if (header == "Bearer ${validAccessToken()}") {
                    respond("ok")
                } else {
                    respond("", HttpStatusCode.Unauthorized, headersOf(HttpHeaders.WWWAuthenticate, "Bearer"))
                }
            }
        }
        return HttpClient(engine) {
            install(ContentNegotiation) { json(json) }
            install(Auth) { KtorAuthConfigurer(session).configure(this) }
        }
    }

    private fun MockRequestHandleScope.respondTokens(response: AuthResponse) = respond(
        content = json.encodeToString(AuthResponse.serializer(), response),
        headers = headersOf(HttpHeaders.ContentType, "application/json"),
    )

    private val signedIn = AuthInfo(id = "u1", accessToken = "acc1", refreshToken = "ref1")

    @Test
    fun `when signed in then requests carry the stored access token`() = runTest {
        val server = Server()
        val client = client(FakeSession(signedIn), server, validAccessToken = { "acc1" }) { error("no refresh expected") }

        val response = client.get("/api")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf<String?>("Bearer acc1"), server.apiAuthHeaders)
    }

    @Test
    fun `when signed out then requests carry no token`() = runTest {
        val server = Server()
        val client = client(FakeSession(null), server, validAccessToken = { "acc1" }) { error("no refresh expected") }

        client.get("/api")

        assertEquals(listOf<String?>(null), server.apiAuthHeaders)
        assertEquals(emptyList(), server.refreshBodies)
    }

    @Test
    fun `when the session changes then the next request uses the new token without clearing any cache`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        var valid = "acc1"
        val client = client(session, server, validAccessToken = { valid }) { error("no refresh expected") }

        client.get("/api")
        session.setAuthInfo(AuthInfo(id = "u2", accessToken = "acc2", refreshToken = "ref2"))
        valid = "acc2"
        client.get("/api")

        assertEquals(listOf<String?>("Bearer acc1", "Bearer acc2"), server.apiAuthHeaders)
    }

    @Test
    fun `when the access token expired then refreshes once and stores the new pair and retries`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        val client = client(session, server, validAccessToken = { "acc2" }) {
            respondTokens(AuthResponse(userId = "u1", accessToken = "acc2", refreshToken = "ref2"))
        }

        val response = client.get("/api")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf(RefreshTokenRequest("ref1")), server.refreshBodies)
        assertEquals(listOf<String?>("Bearer acc1", "Bearer acc2"), server.apiAuthHeaders)
        assertEquals(AuthInfo(id = "u1", accessToken = "acc2", refreshToken = "ref2"), session.state.value)
    }

    @Test
    fun `when the server rejects the refresh token then the session ends`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        val client = client(session, server, validAccessToken = { "never" }) { respondError(HttpStatusCode.Unauthorized) }

        val response = client.get("/api")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertNull(session.state.value)
    }

    @Test
    fun `when the refresh fails for another reason then the session is kept`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        val client = client(session, server, validAccessToken = { "never" }) {
            respondError(HttpStatusCode.ServiceUnavailable)
        }

        val response = client.get("/api")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertEquals(signedIn, session.state.value)
    }

    @Test
    fun `when the refresh call cannot reach the server then the session is kept`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        val client = client(session, server, validAccessToken = { "never" }) { throw IOException("offline") }

        val response = client.get("/api")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertEquals(signedIn, session.state.value)
    }

    @Test
    fun `when the session was signed out during the refresh then the new pair is not stored`() = runTest {
        val server = Server()
        val session = FakeSession(signedIn)
        val client = client(session, server, validAccessToken = { "acc2" }) {
            session.setAuthInfo(null)
            respondTokens(AuthResponse(userId = "u1", accessToken = "acc2", refreshToken = "ref2"))
        }

        client.get("/api")

        assertNull(session.state.value)
    }
}
