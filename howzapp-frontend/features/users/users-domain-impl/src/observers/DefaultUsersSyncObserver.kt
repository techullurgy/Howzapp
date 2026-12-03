package com.techullurgy.howzapp.feature.users.domain.impl.observers

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import com.techullurgy.howzapp.feature.users.domain.api.observers.UsersSyncObserver
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UsersRepository
import com.techullurgy.howzapp.feature.users.domain.api.sync.UsersSyncManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Fills and refreshes the users table while signed in:
 * - every time the connection comes up with a session (sign-in, app start, reconnect): the `OWNER` row, then contacts;
 * - `contacts.sync_trigger`: contacts again;
 * - `user.updated`: the stored user's new profile.
 * Failures are left for the next connection.
 */
@Singleton(binds = [UsersSyncObserver::class])
internal class DefaultUsersSyncObserver(
    @Provided private val scope: CoroutineScope,
    @Provided private val usersRepository: UsersRepository,
    @Provided private val usersSyncManager: UsersSyncManager,
) : UsersSyncObserver {

    private var connectionJob: Job? = null
    private var eventsJob: Job? = null

    override fun observe() {
        if (connectionJob?.isActive != true) {
            connectionJob = combine(
                usersRepository.observeSignedInUserId(),
                usersSyncManager.connectionState
            ) { userId, connection -> userId?.takeIf { connection == AppConnectionState.Connected } }
                .distinctUntilChanged()
                .filter { it != null }
                .onEach {
                    safely { usersRepository.syncOwner() }
                    safely { usersRepository.syncContacts() }
                }
                .launchIn(scope)
        }

        if (eventsJob?.isActive != true) {
            eventsJob = usersSyncManager.events
                .onEach { event ->
                    safely {
                        when (event) {
                            UserEvent.Incoming.ContactsSyncTrigger -> usersRepository.syncContacts()
                            is UserEvent.Incoming.UserUpdated -> usersRepository.applyUserUpdate(event.user)
                        }
                    }
                }
                .launchIn(scope)
        }
    }

    /** One failing sync or event must not end the collection of the following ones. */
    private suspend fun safely(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
