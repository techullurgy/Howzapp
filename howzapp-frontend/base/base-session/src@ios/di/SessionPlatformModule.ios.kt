package com.techullurgy.howzapp.base.session.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.techullurgy.howzapp.base.session.SESSION_DATASTORE_FILE
import com.techullurgy.howzapp.base.session.createSessionDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import org.koin.core.scope.Scope
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@Module
internal actual class SessionPlatformModule {
    /** The app's Documents directory, next to the Room database. */
    @Singleton
    internal actual fun sessionDataStore(@Provided scope: Scope): DataStore<Preferences> =
        createSessionDataStore(documentDirectory() + "/" + SESSION_DATASTORE_FILE)
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val directory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(directory?.path) { "No Documents directory" }
}
