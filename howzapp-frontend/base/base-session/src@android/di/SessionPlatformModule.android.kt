package com.techullurgy.howzapp.base.session.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.techullurgy.howzapp.base.session.SESSION_DATASTORE_FILE
import com.techullurgy.howzapp.base.session.createSessionDataStore
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope

@Module
internal actual class SessionPlatformModule {
    /** App-private files directory (`files/datastore/`), removed with the app's data. */
    @Singleton
    internal actual fun sessionDataStore(@Provided scope: Scope): DataStore<Preferences> {
        val context = scope.get<Context>().applicationContext
        val file = context.filesDir.resolve("datastore/$SESSION_DATASTORE_FILE")
        return createSessionDataStore(file.absolutePath)
    }
}
