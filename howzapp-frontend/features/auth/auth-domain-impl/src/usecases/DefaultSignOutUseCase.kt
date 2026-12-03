package com.techullurgy.howzapp.feature.auth.domain.impl.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import com.techullurgy.howzapp.feature.auth.domain.api.usecases.SignOutUseCase
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * Revokes the session on the server first (it needs the refresh token, which is gone afterwards), then removes the
 * session — the app shows the sign-in screen and the websocket disconnects — and wipes the local data.
 */
@Factory
internal class DefaultSignOutUseCase(
    @Provided private val authRepository: AuthRepository,
) : SignOutUseCase {
    override suspend operator fun invoke() {
        authRepository.revokeSession()
        authRepository.clearSession()
        authRepository.wipeUserData()
    }
}
