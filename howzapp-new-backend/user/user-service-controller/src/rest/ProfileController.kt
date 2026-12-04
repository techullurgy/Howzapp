package com.techullurgy.howzapp.server.user.controller.rest

import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UpdatePrivacyRequest
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.security.TokenClaim
import com.techullurgy.howzapp.server.user.domain.usecase.ProfileService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/** The caller's own profile and privacy settings. */
@RestController
@RequestMapping("/me")
class ProfileController(private val profiles: ProfileService) {

    /**
     * The access token's phone claim lets `/me` create the user when it runs before auth's account-created event
     * arrives (the first call after sign-in).
     */
    @GetMapping
    suspend fun me(actor: Actor, @TokenClaim(PHONE_CLAIM) phone: String?): UserDto = profiles.me(actor, phone).toDto()

    @PatchMapping("/profile")
    suspend fun updateProfile(actor: Actor, @RequestBody request: UpdateProfileRequest): UserDto =
        profiles.updateProfile(actor, request.toChanges()).toDto()

    @GetMapping("/privacy")
    suspend fun privacy(actor: Actor): PrivacySettingsDto = profiles.privacy(actor).toDto()

    @PutMapping("/privacy")
    suspend fun updatePrivacy(actor: Actor, @RequestBody request: UpdatePrivacyRequest): PrivacySettingsDto =
        profiles.updatePrivacy(actor, request.settings.toDomain()).toDto()

    companion object {
        /** Set by the auth service's access tokens. */
        const val PHONE_CLAIM = "phone_number"
    }
}
