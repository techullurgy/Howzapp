package com.techullurgy.howzapp.common.requests

import kotlinx.serialization.Serializable

/** `POST /auth/code/request`: send a one-time sign-in code to [phone] (E.164). */
@Serializable
data class SignInCodeRequest(
    val phone: String,
)

/** `POST /auth/code/verify` → `AuthResponse`: signs in, creating the account on the first sign-in. */
@Serializable
data class VerifySignInCodeRequest(
    val phone: String,
    val code: String,
)

/** `POST /auth/refresh`: exchanges a refresh token for a new token pair (the refresh token is rotated). */
@Serializable
data class RefreshTokenRequest(
    val refreshToken: String,
)

/** `POST /auth/logout`: revokes [refreshToken]. */
@Serializable
data class LogoutRequest(
    val refreshToken: String,
)
