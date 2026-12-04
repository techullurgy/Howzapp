package com.techullurgy.howzapp.server.user.controller.rest

import com.techullurgy.howzapp.common.requests.PresenceQueryRequest
import com.techullurgy.howzapp.common.requests.UserQueryRequest
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.common.responses.UserQueryResponse
import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.user.domain.usecase.PresenceService
import com.techullurgy.howzapp.server.user.domain.usecase.UserDirectory
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

/** Batch lookups of other users (POST because the id lists can be long). Privacy is applied per caller. */
@RestController
class LookupController(
    private val directory: UserDirectory,
    private val presence: PresenceService,
) {

    @PostMapping("/users/query")
    suspend fun users(actor: Actor, @RequestBody request: UserQueryRequest): UserQueryResponse =
        UserQueryResponse(directory.query(actor, request.userIds.toUserIds()).map { it.toDto() })

    @PostMapping("/presence/query")
    suspend fun presence(actor: Actor, @RequestBody request: PresenceQueryRequest): PresenceQueryResponse =
        PresenceQueryResponse(presence.query(actor, request.targetUserIds.toUserIds()).map { it.toDto() })
}
