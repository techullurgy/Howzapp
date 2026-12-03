package com.techullurgy.howzapp.feature.auth.presentation.impl.signin

import androidx.compose.runtime.Immutable

/** The two steps of signing in. */
enum class SignInStep { PHONE, CODE }

/**
 * What the sign-in screen draws; the typed text lives in the ViewModel's `TextFieldState`s.
 *
 * [phone] is the number the code was sent to (code step only), [resendInSeconds] counts down until a new code may be
 * requested, [error] is a user-facing message.
 */
@Immutable
data class SignInUiState(
    val step: SignInStep = SignInStep.PHONE,
    val phone: String? = null,
    val canSubmitPhone: Boolean = false,
    val canSubmitCode: Boolean = false,
    val isBusy: Boolean = false,
    val resendInSeconds: Int = 0,
    val error: String? = null,
)
