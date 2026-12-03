package com.techullurgy.howzapp.feature.auth.domain.impl.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.SignInError
import com.techullurgy.howzapp.feature.auth.domain.api.models.VerifyCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.VerifySignInCodeUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultVerifySignInCodeUseCase(
    @Provided private val authRepository: AuthRepository,
) : VerifySignInCodeUseCase {
    override suspend operator fun invoke(phone: PhoneNumber, code: String): VerifyCodeResult {
        val digits = code.trim()
        if (digits.length != CODE_LENGTH || !digits.all(Char::isDigit)) return VerifyCodeResult.Failed(SignInError.WrongCode)
        return authRepository.verifyCode(phone, digits)
    }

    companion object {
        const val CODE_LENGTH = 6
    }
}
