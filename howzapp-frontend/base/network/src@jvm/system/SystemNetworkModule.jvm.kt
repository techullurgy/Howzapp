package com.techullurgy.howzapp.base.network.system

import com.techullurgy.howzapp.core.network.system.SystemNetworkObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope
import java.net.NetworkInterface
import kotlin.time.Duration.Companion.seconds

@Module
internal actual class SystemNetworkModule {
    /** Desktop has no connectivity callback: checks the network interfaces every 5 seconds. */
    @Singleton
    internal actual fun systemNetworkObserver(@Provided scope: Scope): SystemNetworkObserver {
        val polling = PollingSystemNetworkObserver(interval = 5.seconds, isConnected = ::hasUsableNetworkInterface)
        return object : SystemNetworkObserver {
            override val networkState = polling.networkState.flowOn(Dispatchers.IO)
        }
    }
}

/**
 * True when some interface is up, not loopback and has an address. It does not prove the internet
 * is reachable (the server connection reports that), only that the machine is on a network.
 */
internal fun hasUsableNetworkInterface(): Boolean = try {
    NetworkInterface.getNetworkInterfaces()?.asSequence().orEmpty().any { networkInterface ->
        networkInterface.isUp && !networkInterface.isLoopback && !networkInterface.isVirtual &&
            networkInterface.inetAddresses.hasMoreElements()
    }
} catch (_: Exception) {
    false
}
