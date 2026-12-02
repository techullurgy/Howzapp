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
import com.techullurgy.howzapp.infra.sync.api.SyncConnectionStatus
import com.techullurgy.howzapp.infra.sync.api.SyncManager
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultUserPresenceRepositoryTest {

    private val peer = UserId("peer")

    private class Harness(
        val connection: MutableStateFlow<SyncConnectionStatus>,
        val incoming: MutableSharedFlow<ServerToClient>,
        val queries: MutableList<List<String>>,
        val savedLastSeen: MutableList<Pair<String, Instant>>,
        val repository: DefaultUserPresenceRepository,
        var nextSnapshot: List<PresenceDto>,
    )

    private fun TestScope.harness(
        storedLastSeen: Instant? = null,
        initialConnection: SyncConnectionStatus = SyncConnectionStatus.Connected,
        snapshot: List<PresenceDto> = emptyList(),
    ): Harness {
        val connection = MutableStateFlow(initialConnection)
        val incoming = MutableSharedFlow<ServerToClient>()
        val queries = mutableListOf<List<String>>()
        val saved = mutableListOf<Pair<String, Instant>>()
        lateinit var harness: Harness

        val api = object : PresenceApi {
            override suspend fun queryPresence(userIds: List<String>): Result<List<PresenceDto>> {
                queries += userIds
                return Result.success(harness.nextSnapshot)
            }
        }
        val sync = mock<SyncManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns connection
            every { incomingFlow } returns incoming
        }
        val dao = mock<UserDao> {
            everySuspend { findLastSeen("peer") } returns storedLastSeen
            everySuspend { updateLastSeen(any(), any()) } calls { saved += (it.args[0] as String) to (it.args[1] as Instant) }
        }

        harness = Harness(connection, incoming, queries, saved, DefaultUserPresenceRepository(api, sync, dao, backgroundScope), snapshot)
        return harness
    }

    private fun TestScope.collect(h: Harness): MutableList<UserOnlineStatus> {
        val seen = mutableListOf<UserOnlineStatus>()
        backgroundScope.launch { h.repository.observePresence(peer).collect { seen += it } }
        runCurrent()
        return seen
    }

    @Test
    fun `when observed while connected then fetches a snapshot and shows online`() = runTest {
        val h = harness(snapshot = listOf(PresenceDto("peer", PresenceStateDto.ONLINE)))

        val seen = collect(h)

        assertEquals(listOf(listOf("peer")), h.queries)
        assertEquals(UserOnlineStatus.Online, seen.last())
    }

    @Test
    fun `when a presence change is pushed then the observed status follows it and last seen is stored`() = runTest {
        val h = harness(snapshot = listOf(PresenceDto("peer", PresenceStateDto.ONLINE)))
        val seen = collect(h)

        h.incoming.emit(PresenceServerEvents.PresenceChanged("peer", PresenceStateDto.OFFLINE, lastSeen = 5_000))
        runCurrent()

        assertEquals(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(5_000)), seen.last())
        assertEquals(listOf("peer" to Instant.fromEpochMilliseconds(5_000)), h.savedLastSeen)
    }

    @Test
    fun `when the connection drops then online is not shown and a reconnect refreshes the snapshot`() = runTest {
        val h = harness(
            storedLastSeen = Instant.fromEpochMilliseconds(1_000),
            snapshot = listOf(PresenceDto("peer", PresenceStateDto.ONLINE))
        )
        val seen = collect(h)
        assertEquals(UserOnlineStatus.Online, seen.last())

        h.connection.value = SyncConnectionStatus.Disconnected
        runCurrent()
        assertEquals(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(1_000)), seen.last())

        h.nextSnapshot = listOf(PresenceDto("peer", PresenceStateDto.OFFLINE, lastSeen = 9_000))
        h.connection.value = SyncConnectionStatus.Connected
        runCurrent()

        assertEquals(2, h.queries.size)
        assertEquals(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(9_000)), seen.last())
    }

    @Test
    fun `when disconnected at start then shows the stored last seen without querying`() = runTest {
        val h = harness(
            storedLastSeen = Instant.fromEpochMilliseconds(1_000),
            initialConnection = SyncConnectionStatus.Disconnected
        )

        val seen = collect(h)

        assertEquals(emptyList(), h.queries)
        assertEquals(listOf<UserOnlineStatus>(UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(1_000))), seen)
    }

    @Test
    fun `when presence is hidden by privacy then nothing is shown not even a stored last seen`() = runTest {
        val h = harness(
            storedLastSeen = Instant.fromEpochMilliseconds(1_000),
            snapshot = listOf(PresenceDto("peer", PresenceStateDto.UNKNOWN))
        )

        assertEquals(UserOnlineStatus.None, collect(h).last())
    }

    @Test
    fun `when other users change then the observed user is unaffected`() = runTest {
        val h = harness(snapshot = listOf(PresenceDto("peer", PresenceStateDto.ONLINE)))
        val seen = collect(h)
        val before = seen.size

        h.incoming.emit(PresenceServerEvents.PresenceChanged("someone_else", PresenceStateDto.OFFLINE, lastSeen = 3_000))
        runCurrent()

        assertEquals(before, seen.size)
    }

    @Test
    fun `when mapping presence then applies the connection and privacy rules`() {
        val stored = Instant.fromEpochMilliseconds(1_000)
        val online = PresenceDto("p", PresenceStateDto.ONLINE)

        assertEquals(UserOnlineStatus.Online, online.toOnlineStatus(connected = true, storedLastSeen = stored))
        assertEquals(UserOnlineStatus.LastSeen(stored), online.toOnlineStatus(connected = false, storedLastSeen = stored))
        assertEquals(UserOnlineStatus.None, online.toOnlineStatus(connected = false, storedLastSeen = null))
        assertEquals(UserOnlineStatus.None, (null as PresenceDto?).toOnlineStatus(connected = true, storedLastSeen = null))
        assertEquals(
            UserOnlineStatus.LastSeen(Instant.fromEpochMilliseconds(2_000)),
            PresenceDto("p", PresenceStateDto.OFFLINE, 2_000).toOnlineStatus(connected = true, storedLastSeen = stored)
        )
    }
}
