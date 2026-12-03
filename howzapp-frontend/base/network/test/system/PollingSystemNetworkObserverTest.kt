package com.techullurgy.howzapp.base.network.system

import com.techullurgy.howzapp.core.network.system.SystemNetworkState
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class PollingSystemNetworkObserverTest {

    @Test
    fun `when polled then the current state comes first and later only changes are emitted`() = runTest {
        var online = true
        var probes = 0
        val observer = PollingSystemNetworkObserver(interval = 5.seconds) { probes++; online }
        val states = mutableListOf<SystemNetworkState>()
        val job = observer.networkState.onEach { states += it }.launchIn(backgroundScope)
        runCurrent()

        advanceTimeBy(5.seconds); runCurrent()          // still online: nothing new
        online = false
        advanceTimeBy(5.seconds); runCurrent()          // went offline
        advanceTimeBy(5.seconds); runCurrent()          // still offline: nothing new
        online = true
        advanceTimeBy(5.seconds); runCurrent()          // back online

        assertEquals(
            listOf(SystemNetworkState.Connected, SystemNetworkState.NotConnected, SystemNetworkState.Connected),
            states
        )
        assertEquals(5, probes)
        job.cancel()
    }
}
