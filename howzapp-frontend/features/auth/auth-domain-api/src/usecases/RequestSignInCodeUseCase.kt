package com.techullurgy.howzapp.feature.auth.domain.api.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult

/** Sends a one-time sign-in code to [phone] (also used to resend it). */
interface RequestSignInCodeUseCase {
    suspend operator fun invoke(phone: PhoneNumber): RequestCodeResult
}
