package com.techullurgy.howzapp.feature.auth.data.remote

import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import kotlinx.io.IOException

/**
 * The server's answer as a [SignInError]: 400 → invalid number, 401 → wrong code, 410 → code expired,
 * 429 → too many attempts; no answer at all → no connection.
 */
internal fun Throwable.toSignInError(): SignInError = when (this) {
    is HttpException -> when (status) {
        400 -> SignInError.InvalidPhoneNumber
        401, 403 -> SignInError.WrongCode
        410 -> SignInError.CodeExpired
        429 -> SignInError.TooManyAttempts
        else -> SignInError.Unknown
    }
    is IOException -> SignInError.NoConnection
    else -> SignInError.Unknown
}
