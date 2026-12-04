package com.techullurgy.howzapp.server.auth.controller.rest

import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.server.auth.domain.model.Session

internal fun Session.toResponse() = AuthResponse(
    userId = userId.value,
    accessToken = accessToken,
    refreshToken = refreshToken,
    isNewUser = isNewUser,
)
