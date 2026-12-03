package com.techullurgy.howzapp.base.network.system

import com.techullurgy.howzapp.core.network.system.SystemNetworkObserver
import com.techullurgy.howzapp.core.network.system.SystemNetworkState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration

/**
 * For platforms without a connectivity callback (desktop): asks [isConnected] every [interval] and
 * emits only changes, starting with the current state.
 */
internal class PollingSystemNetworkObserver(
    private val interval: Duration,
    private val isConnected: () -> Boolean,
) : SystemNetworkObserver {

    override val networkState: Flow<SystemNetworkState> = flow {
        while (true) {
            emit(if (isConnected()) SystemNetworkState.Connected else SystemNetworkState.NotConnected)
            delay(interval)
        }
    }.distinctUntilChanged()
}
