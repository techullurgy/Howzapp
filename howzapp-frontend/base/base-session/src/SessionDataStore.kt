package com.techullurgy.howzapp.base.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/** File name of the session store, inside each platform's app storage directory. */
internal const val SESSION_DATASTORE_FILE = "session.preferences_pb"

/** The session store at [absolutePath]. Create one per file per process (DataStore requires it). */
internal fun createSessionDataStore(absolutePath: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { absolutePath.toPath() })
