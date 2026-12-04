@file:Suppress("unused")

package com.techullurgy.howzapp.base.session.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope

/** Where the session DataStore file lives on each platform. */
@Module
internal expect class SessionPlatformModule {
    @Singleton
    internal fun sessionDataStore(@Provided scope: Scope): DataStore<Preferences>
}
