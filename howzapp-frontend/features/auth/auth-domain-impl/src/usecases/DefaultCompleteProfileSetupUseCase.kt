package com.techullurgy.howzapp.feature.auth.domain.impl.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.CompleteProfileSetupUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultCompleteProfileSetupUseCase(
    @Provided private val authRepository: AuthRepository,
) : CompleteProfileSetupUseCase {
    override suspend operator fun invoke() = authRepository.setProfileSetupPending(false)
}
