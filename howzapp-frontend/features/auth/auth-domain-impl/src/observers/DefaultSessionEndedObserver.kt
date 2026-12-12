package com.techullurgy.howzapp.feature.auth.domain.impl.observers

import com.techullurgy.howzapp.feature.auth.domain.api.models.AuthState
import com.techullurgy.howzapp.feature.auth.domain.api.observers.SessionEndedObserver
import com.techullurgy.howzapp.feature.auth.domain.api.repositories.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.runningFold
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Wipes the local data each time the state goes from signed in to signed out. That covers a forced sign-out (the
 * server rejected the refresh token: `KtorAuthConfigurer` only clears the session) as well as [SignOutUseCase]
 * (which wipes too; a second wipe is harmless). Starting the app signed out wipes nothing.
 */
@Singleton(binds = [SessionEndedObserver::class])
internal class DefaultSessionEndedObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val authRepository: AuthRepository,
) : SessionEndedObserver {

    private var job: Job? = null

    override fun observe() {
        if (job?.isActive == true) return
        job = authRepository.observeAuthState()
            .map { it is AuthState.SignedIn }
            .runningFold(false to false) { (_, wasSignedIn), signedIn -> wasSignedIn to signedIn }
            .onEach { (wasSignedIn, signedIn) ->
                if (wasSignedIn && !signedIn) {
                    try {
                        authRepository.wipeUserData()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            .launchIn(scope)
    }
}
