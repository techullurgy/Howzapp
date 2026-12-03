package com.techullurgy.howzapp.feature.auth.domain.impl.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.PhoneNumber
import com.techullurgy.howzapp.feature.auth.domain.api.models.RequestCodeResult
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.RequestSignInCodeUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultRequestSignInCodeUseCase(
    @Provided private val authRepository: AuthRepository,
) : RequestSignInCodeUseCase {
    override suspend operator fun invoke(phone: PhoneNumber): RequestCodeResult = authRepository.requestCode(phone)
}
