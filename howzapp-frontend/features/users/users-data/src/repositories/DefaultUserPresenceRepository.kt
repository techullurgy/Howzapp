@file:Suppress("unused")

package com.techullurgy.howzapp.feature.users.data.repositories

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.dto.PresenceStateDto
import com.techullurgy.howzapp.common.websocket.ClientToServer
import com.techullurgy.howzapp.common.websocket.PresenceServerEvents
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.feature.users.data.remote.PresenceApi
import com.techullurgy.howzapp.feature.users.db.dao.UserDao
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import com.techullurgy.howzapp.feature.users.domain.api.models.UserOnlineStatus
import com.techullurgy.howzapp.feature.users.domain.api.repositories.UserPresenceRepository
import com.techullurgy.howzapp.infra.sync.api.SyncConnectionStatus
import com.techullurgy.howzapp.infra.sync.api.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Instant

/**
 * Presence follows the server's model: a snapshot query for the users on screen, then pushed
 * `presence.changed` events (sent only to users allowed to see them).
 *
 * - A fresh snapshot is fetched every time the connection becomes Connected while a user is
 *   observed, because changes made while offline were never pushed.
 * - While disconnected, nobody is shown as online (that could be stale); the last seen time is.
 * - Last seen times are stored on the user row, so they show immediately next time.
 */
@Singleton(binds = [UserPresenceRepository::class])
internal class DefaultUserPresenceRepository(
    private val presenceApi: PresenceApi,
    @Provided private val syncManager: SyncManager<ServerToClient, ClientToServer>,
    @Provided private val userDao: UserDao,
    @Provided scope: CoroutineScope,
) : UserPresenceRepository {

    private val known = MutableStateFlow<Map<String, PresenceDto>>(emptyMap())

    init {
        syncManager.incomingFlow
            .filterIsInstance<PresenceServerEvents.PresenceChanged>()
            .onEach { remember(PresenceDto(it.userId, it.state, it.lastSeen)) }
            .launchIn(scope)
    }

    override fun observePresence(userId: UserId): Flow<UserOnlineStatus> = channelFlow {
        val storedLastSeen = userDao.findLastSeen(userId.id)

        launch {
            syncManager.connectionStatus
                .filter { it == SyncConnectionStatus.Connected }
                .collect {
                    presenceApi.queryPresence(listOf(userId.id))
                        .onSuccess { presences -> presences.forEach { remember(it) } }
                }
        }

        combine(
            known.map { it[userId.id] }.distinctUntilChanged(),
            syncManager.connectionStatus
        ) { presence, connection ->
            presence.toOnlineStatus(
                connected = connection == SyncConnectionStatus.Connected,
                storedLastSeen = storedLastSeen
            )
        }
            .distinctUntilChanged()
            .collect { send(it) }
    }

    private suspend fun remember(presence: PresenceDto) {
        known.update { it + (presence.userId to presence) }
        presence.lastSeen?.let { userDao.updateLastSeen(presence.userId, Instant.fromEpochMilliseconds(it)) }
    }
}

internal fun PresenceDto?.toOnlineStatus(connected: Boolean, storedLastSeen: Instant?): UserOnlineStatus {
    val lastSeen = this?.lastSeen?.let(Instant::fromEpochMilliseconds) ?: storedLastSeen
    fun lastSeenOrNone() = lastSeen?.let { UserOnlineStatus.LastSeen(it) } ?: UserOnlineStatus.None

    return when (this?.state) {
        PresenceStateDto.ONLINE -> if (connected) UserOnlineStatus.Online else lastSeenOrNone()
        PresenceStateDto.OFFLINE -> lastSeenOrNone()
        // Hidden by their privacy settings: show nothing, not even an older last seen.
        PresenceStateDto.UNKNOWN -> UserOnlineStatus.None
        null -> lastSeenOrNone()
    }
}
