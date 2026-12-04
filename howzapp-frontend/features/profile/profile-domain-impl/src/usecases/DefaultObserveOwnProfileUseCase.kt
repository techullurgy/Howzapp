package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.usecases.ObserveOwnProfileUseCase
import com.techullurgy.howzapp.feature.users.domain.api.models.User
import com.techullurgy.howzapp.feature.users.domain.api.usecases.ObserveOwnerUserUseCase
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

@Factory
internal class DefaultObserveOwnProfileUseCase(
    @Provided private val observeOwnerUserUseCase: ObserveOwnerUserUseCase,
) : ObserveOwnProfileUseCase {
    override fun invoke(): Flow<User?> = observeOwnerUserUseCase()
}
