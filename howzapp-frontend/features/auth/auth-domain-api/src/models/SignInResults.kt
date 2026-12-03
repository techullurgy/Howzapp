package com.techullurgy.howzapp.feature.auth.domain.api.models

/** Why a sign-in step failed, as far as the user needs to know. */
sealed interface SignInError {
    /** The server does not accept this number. */
    data object InvalidPhoneNumber : SignInError

    /** The code is wrong. */
    data object WrongCode : SignInError

    /** The code expired or was used up; a new one must be requested. */
    data object CodeExpired : SignInError

    /** Too many requests or attempts; try again later. */
    data object TooManyAttempts : SignInError

    /** The server could not be reached. */
    data object NoConnection : SignInError

    data object Unknown : SignInError
}

sealed interface RequestCodeResult {
    /** A code was sent; a new one may be requested after [resendAfterSeconds]. */
    data class CodeSent(val resendAfterSeconds: Int) : RequestCodeResult
    data class Failed(val error: SignInError) : RequestCodeResult
}

sealed interface VerifyCodeResult {
    /** Signed in; the session is stored. [isNewUser]: the account was created by this sign-in. */
    data class SignedIn(val isNewUser: Boolean) : VerifyCodeResult
    data class Failed(val error: SignInError) : VerifyCodeResult
}
