package com.techullurgy.howzapp.base.network.system

import com.techullurgy.howzapp.core.network.system.SystemNetworkObserver
import com.techullurgy.howzapp.core.network.system.SystemNetworkState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.DISPATCH_QUEUE_SERIAL_WITH_AUTORELEASE_POOL
import platform.darwin.dispatch_queue_create

@Module
internal actual class SystemNetworkModule {
    @Singleton
    internal actual fun systemNetworkObserver(@Provided scope: Scope): SystemNetworkObserver =
        IosSystemNetworkObserver()
}

/** Follows the system network path with `NWPathMonitor`; connected while the path is satisfied. */
internal class IosSystemNetworkObserver : SystemNetworkObserver {

    override val networkState: Flow<SystemNetworkState> = callbackFlow {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path ->
            trySend(
                if (nw_path_get_status(path) == nw_path_status_satisfied) SystemNetworkState.Connected
                else SystemNetworkState.NotConnected
            )
        }
        // The first update arrives right after start, with the current path.
        nw_path_monitor_set_queue(monitor, dispatch_queue_create("howzapp.network-monitor", DISPATCH_QUEUE_SERIAL_WITH_AUTORELEASE_POOL))
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }.distinctUntilChanged()
}
