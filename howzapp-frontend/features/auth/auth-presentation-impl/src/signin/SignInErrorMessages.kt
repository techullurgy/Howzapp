package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError

/** The message shown under the field for a failed sign-in step. */
internal fun SignInError.toMessage(): String = when (this) {
    SignInError.InvalidPhoneNumber -> "Enter a valid phone number with its country code."
    SignInError.WrongCode -> "That code is not right. Check it and try again."
    SignInError.CodeExpired -> "This code has expired. Request a new one."
    SignInError.TooManyAttempts -> "Too many attempts. Try again in a few minutes."
    SignInError.NoConnection -> "No connection. Check your internet and try again."
    SignInError.Unknown -> "Something went wrong. Try again."
}
