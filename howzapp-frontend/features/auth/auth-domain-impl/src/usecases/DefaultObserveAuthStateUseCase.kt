package com.techullurgy.howzapp.feature.auth.domain.impl.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.ObserveAuthStateUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveAuthStateUseCase(
    @Provided private val authRepository: AuthRepository,
) : ObserveAuthStateUseCase {
    override operator fun invoke(): Flow<AuthState> = authRepository.observeAuthState()
}
