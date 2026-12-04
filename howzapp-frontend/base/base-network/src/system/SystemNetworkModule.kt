@file:Suppress("unused")

package com.techullurgy.howzapp.base.network.system

import com.techullurgy.howzapp.core.network.system.SystemNetworkObserver
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope

/** The platform's [SystemNetworkObserver]: whether the device currently has a usable network. */
@Module
internal expect class SystemNetworkModule {
    @Singleton
    internal fun systemNetworkObserver(@Provided scope: Scope): SystemNetworkObserver
}
