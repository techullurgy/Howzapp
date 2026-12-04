package com.techullurgy.howzapp.feature.auth.domain.api.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult

/** Signs in with the [code] sent to [phone]. A code that is not 6 digits fails without a server call. */
interface VerifySignInCodeUseCase {
    suspend operator fun invoke(phone: PhoneNumber, code: String): VerifyCodeResult
}
