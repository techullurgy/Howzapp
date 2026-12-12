package com.techullurgy.howzapp.feature.users.domain.impl

import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.feature.users.domain.api.events.UserEvent
import com.techullurgy.howzapp.feature.users.domain.impl.observers.DefaultUsersSyncObserver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class UsersSyncObserverTest {

    private class Harness(val repository: FakeUsersRepository, val sync: FakeUsersSyncManager)

    private fun TestScope.started(): Harness {
        val repository = FakeUsersRepository()
        val sync = FakeUsersSyncManager()
        DefaultUsersSyncObserver(backgroundScope, repository, sync).observe()
        runCurrent()
        return Harness(repository, sync)
    }

    @Test
    fun `when connected while signed in then the owner and then the contacts are synced`() = runTest {
        val h = started()

        h.repository.signedInUserId.value = "me"
        runCurrent()
        assertEquals(emptyList(), h.repository.calls, "not connected yet")

        h.sync.connectionState.value = AppConnectionState.Connected
        runCurrent()

        assertEquals(listOf("syncOwner", "syncContacts"), h.repository.calls)
    }

    @Test
    fun `when connected while signed out then nothing is synced`() = runTest {
        val h = started()

        h.sync.connectionState.value = AppConnectionState.Connected
        runCurrent()

        assertEquals(emptyList(), h.repository.calls)
    }

    @Test
    fun `when the connection comes back then everything is synced again`() = runTest {
        val h = started()
        h.repository.signedInUserId.value = "me"
        h.sync.connectionState.value = AppConnectionState.Connected
        runCurrent()

        h.sync.connectionState.value = AppConnectionState.Disconnected
        runCurrent()
        h.sync.connectionState.value = AppConnectionState.Connected
        runCurrent()

        assertEquals(listOf("syncOwner", "syncContacts", "syncOwner", "syncContacts"), h.repository.calls)
    }

    @Test
    fun `when another user signs in on the same connection then their data is synced`() = runTest {
        val h = started()
        h.sync.connectionState.value = AppConnectionState.Connected
        h.repository.signedInUserId.value = "me"
        runCurrent()

        h.repository.signedInUserId.value = "someone-else"
        runCurrent()

        assertEquals(listOf("syncOwner", "syncContacts", "syncOwner", "syncContacts"), h.repository.calls)
    }

    @Test
    fun `when the owner sync fails then contacts are still synced and later events still handled`() = runTest {
        val h = started()
        h.repository.failSync = true
        h.repository.signedInUserId.value = "me"
        h.sync.connectionState.value = AppConnectionState.Connected
        runCurrent()

        h.sync.events.emit(UserEvent.Incoming.ContactsSyncTrigger)
        runCurrent()

        assertEquals(listOf("syncOwner", "syncContacts", "syncContacts"), h.repository.calls)
    }

    @Test
    fun `when a user update is pushed then it is applied`() = runTest {
        val h = started()

        h.sync.events.emit(UserEvent.Incoming.UserUpdated(user("alice")))
        runCurrent()

        assertEquals(listOf("applyUserUpdate:alice"), h.repository.calls)
    }
}
