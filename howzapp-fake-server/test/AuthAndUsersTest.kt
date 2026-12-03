package com.techullurgy.howzapp.fakeserver

import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.PresenceQueryRequest
import com.techullurgy.howzapp.common.requests.RefreshTokenRequest
import com.techullurgy.howzapp.common.requests.SignInCodeRequest
import com.techullurgy.howzapp.common.requests.UpdatePrivacyRequest
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.common.requests.UserQueryRequest
import com.techullurgy.howzapp.common.requests.VerifySignInCodeRequest
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.common.responses.SyncHandshakeResponse
import com.techullurgy.howzapp.common.responses.UserQueryResponse
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.UserServerEvents
import com.techullurgy.howzapp.fakeserver.seed.SeedData
import io.ktor.client.call.body
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthAndUsersTest {

    @Test
    fun `demo phone signs in as Alex and refresh tokens rotate`() = fakeServerTest { _, client ->
        val code = client.postJson("/auth/code/request", null, SignInCodeRequest(SeedData.DEMO_PHONE)).body<SignInCodeResponse>()
        assertEquals(30, code.resendAfterSeconds)

        val wrong = client.postJson("/auth/code/verify", null, VerifySignInCodeRequest(SeedData.DEMO_PHONE, "111111"))
        assertEquals(HttpStatusCode.Unauthorized, wrong.status)
        assertEquals(HttpStatusCode.Gone, client.postJson("/auth/code/verify", null, VerifySignInCodeRequest(SeedData.DEMO_PHONE, "000000")).status)
        assertEquals(HttpStatusCode.TooManyRequests, client.postJson("/auth/code/verify", null, VerifySignInCodeRequest(SeedData.DEMO_PHONE, "999999")).status)
        assertEquals(HttpStatusCode.BadRequest, client.postJson("/auth/code/request", null, SignInCodeRequest("12345")).status)

        val session = client.postJson("/auth/code/verify", null, VerifySignInCodeRequest(SeedData.DEMO_PHONE, "123456")).body<AuthResponse>()
        assertEquals(SeedData.ME, session.userId)
        assertFalse(session.isNewUser)

        val me = client.get("/me") { bearerAuth(session.accessToken) }.body<UserDto>()
        assertEquals("Alex Morgan", me.displayName)
        assertEquals("http://localhost/media/profile_pic_1", me.avatarUrl)

        val refreshed = client.postJson("/auth/refresh", null, RefreshTokenRequest(session.refreshToken)).body<AuthResponse>()
        assertNotEquals(session.refreshToken, refreshed.refreshToken)
        assertEquals(HttpStatusCode.Unauthorized, client.postJson("/auth/refresh", null, RefreshTokenRequest(session.refreshToken)).status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/me").status)
    }

    @Test
    fun `a new phone gets an account with contacts and chats`() = fakeServerTest { _, client ->
        val session = client.postJson("/auth/code/verify", null, VerifySignInCodeRequest("+447700900123", "123456")).body<AuthResponse>()
        assertTrue(session.isNewUser)

        val contacts = client.get("/contacts") { bearerAuth(session.accessToken) }.body<ContactsResponse>().contacts
        assertEquals(5, contacts.size)
        val handshake = client.postJson("/api/v1/sync/handshake", session.accessToken, Unit).body<SyncHandshakeResponse>()
        assertEquals(2, handshake.conversations.size) // welcome chat + trip group
    }

    @Test
    fun `privacy settings shape users and presence`() = fakeServerTest { _, client ->
        val users = client.postJson("/users/query", ALEX, UserQueryRequest(listOf("u-omar", "u-emma", "u-nobody")))
            .body<UserQueryResponse>().users.associateBy { it.userId }
        assertEquals(2, users.size)
        assertNull(users.getValue("u-omar").about) // about: contacts only, and Alex is not in Omar's contacts
        assertNull(users.getValue("u-emma").avatarUrl) // photo: nobody

        val presence = client.postJson("/presence/query", ALEX, PresenceQueryRequest(listOf("u-maya", "u-liam", "u-sofia", "u-omar")))
            .body<PresenceQueryResponse>().presences.associateBy { it.userId }
        assertEquals(PresenceStateDto.ONLINE, presence.getValue("u-maya").state)
        assertEquals(PresenceStateDto.OFFLINE, presence.getValue("u-liam").state)
        assertNotNull(presence.getValue("u-liam").lastSeen)
        assertEquals(PresenceStateDto.UNKNOWN, presence.getValue("u-sofia").state)
        assertEquals(PresenceStateDto.UNKNOWN, presence.getValue("u-omar").state)
    }

    @Test
    fun `profile changes reach contacts as user updated and presence follows the websocket`() = fakeServerTest { _, client ->
        client.webSocket("/ws", request = { bearerAuth(MAYA) }) {
            val maya = this
            client.webSocket("/ws", request = { bearerAuth("dev-u-liam") }) {
                // Liam connected: Maya (his contact) sees him online.
                val online = maya.awaitEvent<PresenceServerEvents.PresenceChanged> { it.userId == "u-liam" }
                assertEquals(PresenceStateDto.ONLINE, online.state)
            }
            val offline = awaitEvent<PresenceServerEvents.PresenceChanged> { it.userId == "u-liam" }
            assertEquals(PresenceStateDto.OFFLINE, offline.state)
            assertNotNull(offline.lastSeen)

            val updated = client.patch("/me/profile") {
                bearerAuth(ALEX)
                contentType(ContentType.Application.Json)
                setBody(UpdateProfileRequest(displayName = "Alex M.", avatarUrl = "http://10.0.2.2:8080/media/upload-abc"))
            }.body<UserDto>()
            assertEquals("http://localhost/media/upload-abc", updated.avatarUrl)
            val event = awaitEvent<UserServerEvents.UserUpdated> { it.user.userId == "u-alex" }
            assertEquals("Alex M.", event.user.displayName)
            assertEquals("http://localhost/media/upload-abc", event.user.avatarUrl)
        }
    }

    @Test
    fun `privacy can be read and changed`() = fakeServerTest { _, client ->
        val settings = PrivacySettingsDto(PrivacyAudienceDto.NOBODY, PrivacyAudienceDto.CONTACTS, PrivacyAudienceDto.EVERYONE)
        val saved = client.put("/me/privacy") {
            bearerAuth(ALEX)
            contentType(ContentType.Application.Json)
            setBody(UpdatePrivacyRequest(settings))
        }.body<PrivacySettingsDto>()
        assertEquals(settings, saved)
        assertEquals(settings, client.get("/me/privacy") { bearerAuth(ALEX) }.body<PrivacySettingsDto>())

        val presence = client.postJson("/presence/query", MAYA, PresenceQueryRequest(listOf("u-alex")))
            .body<PresenceQueryResponse>().presences.single()
        assertEquals(PresenceStateDto.UNKNOWN, presence.state)
    }
}
