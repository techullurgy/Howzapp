package com.techullurgy.howzapp.server.user.controller.rest

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.dto.PrivacyAudienceDto
import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.common.responses.UserQueryResponse
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.security.ActorArgumentResolver
import com.techullurgy.howzapp.server.platform.security.TokenClaimArgumentResolver
import com.techullurgy.howzapp.server.platform.web.error.ApiExceptionHandler
import com.techullurgy.howzapp.server.platform.web.error.ApiProblem
import com.techullurgy.howzapp.server.user.domain.CannotAddSelf
import com.techullurgy.howzapp.server.user.domain.ContactNotFound
import com.techullurgy.howzapp.server.user.domain.model.Audience
import com.techullurgy.howzapp.server.user.domain.model.PresenceState
import com.techullurgy.howzapp.server.user.domain.model.PresenceView
import com.techullurgy.howzapp.server.user.domain.model.PrivacySettings
import com.techullurgy.howzapp.server.user.domain.model.ProfileChanges
import com.techullurgy.howzapp.server.user.domain.model.UserView
import com.techullurgy.howzapp.server.user.domain.usecase.ContactService
import com.techullurgy.howzapp.server.user.domain.usecase.PresenceService
import com.techullurgy.howzapp.server.user.domain.usecase.ProfileService
import com.techullurgy.howzapp.server.user.domain.usecase.UserDirectory
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.context.ReactiveSecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.server.WebFilter
import java.time.Instant
import kotlin.test.assertEquals

class UserControllersTest {
    private val profiles = mockk<ProfileService>()
    private val directory = mockk<UserDirectory>()
    private val contacts = mockk<ContactService>(relaxUnitFun = true)
    private val presence = mockk<PresenceService>()

    private val ann = Actor(UserId("u1"))
    private val annView = UserView(UserId("u1"), "+15550000001", "Ann", null, "Hi")
    private val bobView = UserView(UserId("u2"), "+15550000002", null, "https://cdn/b.png", null)

    /** Signs every request in as u1, with or without the phone claim, the way the resource server would. */
    private fun client(phone: String? = "+15550000001"): WebTestClient {
        val jwt = Jwt.withTokenValue("token").header("alg", "RS256").subject("u1")
            .apply { if (phone != null) claim(ProfileController.PHONE_CLAIM, phone) }
            .build()
        val signedIn = WebFilter { exchange, chain ->
            chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(JwtAuthenticationToken(jwt, emptyList())))
        }
        return WebTestClient.bindToController(ProfileController(profiles), ContactsController(directory, contacts), LookupController(directory, presence))
            .controllerAdvice(ApiExceptionHandler())
            .argumentResolvers { it.addCustomResolver(ActorArgumentResolver(), TokenClaimArgumentResolver()) }
            .webFilter<WebTestClient.ControllerSpec>(signedIn)
            .build()
    }

    private fun WebTestClient.send(method: HttpMethod, path: String, json: String? = null) =
        method(method).uri(path).contentType(MediaType.APPLICATION_JSON).apply { if (json != null) bodyValue(json) }.exchange()

    private inline fun <reified T> WebTestClient.ResponseSpec.body(status: HttpStatus = HttpStatus.OK): T =
        Json.decodeFromString(expectStatus().isEqualTo(status).expectBody<String>().returnResult().responseBody.orEmpty())

    @Test
    fun `me passes the token's phone claim along`() {
        coEvery { profiles.me(ann, "+15550000001") } returns annView
        coEvery { profiles.me(ann, null) } returns annView

        assertEquals(UserDto("u1", "+15550000001", "Ann", null, "Hi"), client().send(HttpMethod.GET, "/me").body<UserDto>())
        client(phone = null).send(HttpMethod.GET, "/me").expectStatus().isOk

        coVerify { profiles.me(ann, "+15550000001") }
        coVerify { profiles.me(ann, null) }
    }

    @Test
    fun `profile edits map to changes`() {
        coEvery { profiles.updateProfile(ann, ProfileChanges(displayName = "Ann", removeAvatar = true)) } returns annView

        val response = client().send(HttpMethod.PATCH, "/me/profile", """{"displayName":"Ann","removeAvatar":true}""").body<UserDto>()

        assertEquals("Ann", response.displayName)
    }

    @Test
    fun `privacy is read and replaced`() {
        val settings = PrivacySettings(lastSeen = Audience.NOBODY, profilePhoto = Audience.CONTACTS)
        coEvery { profiles.privacy(ann) } returns PrivacySettings()
        coEvery { profiles.updatePrivacy(ann, settings) } returns settings

        assertEquals(
            PrivacySettingsDto(PrivacyAudienceDto.EVERYONE, PrivacyAudienceDto.EVERYONE, PrivacyAudienceDto.EVERYONE),
            client().send(HttpMethod.GET, "/me/privacy").body<PrivacySettingsDto>(),
        )
        assertEquals(
            PrivacySettingsDto(PrivacyAudienceDto.NOBODY, PrivacyAudienceDto.CONTACTS, PrivacyAudienceDto.EVERYONE),
            client().send(
                HttpMethod.PUT,
                "/me/privacy",
                """{"settings":{"lastSeen":"NOBODY","profilePhoto":"CONTACTS","about":"EVERYONE"}}""",
            ).body<PrivacySettingsDto>(),
        )
    }

    @Test
    fun `contacts are listed, added and removed`() {
        coEvery { directory.contacts(ann) } returns listOf(bobView)
        coEvery { contacts.add(ann, "+15550000002", null) } returns bobView
        coEvery { contacts.add(ann, "+15550000009", null) } throws ContactNotFound()
        coEvery { contacts.add(ann, null, UserId("u1")) } throws CannotAddSelf()

        assertEquals(listOf("u2"), client().send(HttpMethod.GET, "/contacts").body<ContactsResponse>().contacts.map { it.userId })
        assertEquals("u2", client().send(HttpMethod.POST, "/contacts", """{"phone":"+15550000002"}""").body<UserDto>().userId)
        assertEquals("user.contact_not_found", client().send(HttpMethod.POST, "/contacts", """{"phone":"+15550000009"}""").body<ApiProblem>(HttpStatus.NOT_FOUND).code)
        client().send(HttpMethod.POST, "/contacts", """{"userId":"u1"}""").expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
        client().send(HttpMethod.DELETE, "/contacts/u2").expectStatus().isNoContent

        coVerify { contacts.remove(ann, UserId("u2")) }
    }

    @Test
    fun `users and presence are looked up in batches`() {
        coEvery { directory.query(ann, listOf(UserId("u2"), UserId("u3"))) } returns listOf(bobView)
        coEvery { presence.query(ann, listOf(UserId("u2"))) } returns
            listOf(PresenceView(UserId("u2"), PresenceState.OFFLINE, Instant.ofEpochMilli(7_000)))

        assertEquals(
            UserQueryResponse(listOf(UserDto("u2", "+15550000002", null, "https://cdn/b.png", null))),
            client().send(HttpMethod.POST, "/users/query", """{"userIds":["u2","u3"]}""").body<UserQueryResponse>(),
        )
        assertEquals(
            PresenceQueryResponse(listOf(PresenceDto("u2", PresenceStateDto.OFFLINE, 7_000))),
            client().send(HttpMethod.POST, "/presence/query", """{"targetUserIds":["u2"]}""").body<PresenceQueryResponse>(),
        )
    }

    @Test
    fun `a malformed user id is a 400`() {
        val problem = client().send(HttpMethod.POST, "/users/query", """{"userIds":[" "]}""").body<ApiProblem>(HttpStatus.BAD_REQUEST)

        assertEquals("request.user_id_invalid", problem.code)
        coVerify(exactly = 0) { directory.query(any(), any()) }
    }
}
