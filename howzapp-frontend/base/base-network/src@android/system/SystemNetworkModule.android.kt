package com.techullurgy.howzapp.base.network.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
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

@Module
internal actual class SystemNetworkModule {
    @Singleton
    internal actual fun systemNetworkObserver(@Provided scope: Scope): SystemNetworkObserver =
        AndroidSystemNetworkObserver(scope.get<Context>().applicationContext)
}

/**
 * Follows the default network through [ConnectivityManager]. Connected when it can reach the
 * internet and Android has validated it (so captive portals count as not connected).
 * Needs `android.permission.ACCESS_NETWORK_STATE` (declared in the app manifest).
 */
internal class AndroidSystemNetworkObserver(context: Context) : SystemNetworkObserver {

    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    override val networkState: Flow<SystemNetworkState> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.toState())
            }

            override fun onLost(network: Network) {
                trySend(SystemNetworkState.NotConnected)
            }

            override fun onUnavailable() {
                trySend(SystemNetworkState.NotConnected)
            }
        }
        val current = connectivityManager.activeNetwork?.let(connectivityManager::getNetworkCapabilities)
        trySend(current?.toState() ?: SystemNetworkState.NotConnected)
        connectivityManager.registerDefaultNetworkCallback(callback)
        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun NetworkCapabilities.toState(): SystemNetworkState =
        if (hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        ) SystemNetworkState.Connected else SystemNetworkState.NotConnected
}
