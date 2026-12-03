package com.techullurgy.howzapp.feature.auth.domain.api.usecases

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import kotlinx.coroutines.flow.Flow

/** Signed in or out, as stored; the app shell gates on it. */
interface ObserveAuthStateUseCase {
    operator fun invoke(): Flow<AuthState>
}
