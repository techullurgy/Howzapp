package com.techullurgy.howzapp.server.auth.domain.model

import com.techullurgy.howzapp.server.platform.domain.UserId

/** What a successful sign-in or refresh hands to the client. [refreshToken] is the plain value (stored only hashed). */
data class Session(
    val userId: UserId,
    val accessToken: String,
    val refreshToken: String,
    val isNewUser: Boolean,
)
