package com.techullurgy.howzapp.base.session.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.techullurgy.howzapp.base.session.SESSION_DATASTORE_FILE
import com.techullurgy.howzapp.base.session.createSessionDataStore
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope
import java.io.File

@Module
internal actual class SessionPlatformModule {
    /** `~/.howzapp/` (DataStore creates the directory). */
    @Singleton
    internal actual fun sessionDataStore(@Provided scope: Scope): DataStore<Preferences> {
        val file = File(File(System.getProperty("user.home"), ".howzapp"), SESSION_DATASTORE_FILE)
        return createSessionDataStore(file.absolutePath)
    }
}
