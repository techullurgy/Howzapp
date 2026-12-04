package com.techullurgy.howzapp.common.responses

import kotlinx.serialization.Serializable

/**
 * A new session: returned by sign-in and by `POST /auth/refresh`. [isNewUser] is true only on the sign-in that created
 * the account.
 */
@Serializable
data class AuthResponse(
    val userId: String,
    val accessToken: String,
    val refreshToken: String,
    val isNewUser: Boolean = false,
)

/** `POST /auth/code/request`: a code was sent; a new one may be requested after [resendAfterSeconds]. */
@Serializable
data class SignInCodeResponse(
    val resendAfterSeconds: Int,
)
