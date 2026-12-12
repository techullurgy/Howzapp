package com.techullurgy.howzapp.base.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.techullurgy.howzapp.core.session.AuthInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DataStoreUserSessionPreferencesTest {

    private val file: Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "session-test-${Random.nextLong()}.preferences_pb"
    private val auth = AuthInfo(id = "user_1", accessToken = "access", refreshToken = "refresh")

    @AfterTest
    fun cleanUp() {
        FileSystem.SYSTEM.delete(file, mustExist = false)
    }

    /** One DataStore per file at a time; [job] is cancelled to "close" it, like the process ending. */
    private fun openStore(job: Job): DataStore<Preferences> =
        PreferenceDataStoreFactory.createWithPath(scope = CoroutineScope(Dispatchers.Default + job)) { file }

    @Test
    fun `when nothing is stored then the user is signed out`() = runTest {
        val job = Job()
        val session = DataStoreUserSessionPreferences(openStore(job))

        assertNull(session.observeAuthInfo().first())
        job.cancelAndJoin()
    }

    @Test
    fun `when signing in then signing out then the stored session follows`() = runTest {
        val job = Job()
        val session = DataStoreUserSessionPreferences(openStore(job))

        session.setAuthInfo(auth)
        assertEquals(auth, session.observeAuthInfo().first())

        session.setAuthInfo(null)
        assertNull(session.observeAuthInfo().first())
        job.cancelAndJoin()
    }

    @Test
    fun `when the app restarts then the session is read back from the file`() = runTest {
        val firstRun = Job()
        DataStoreUserSessionPreferences(openStore(firstRun)).setAuthInfo(auth)
        firstRun.cancelAndJoin()

        val secondRun = Job()
        assertEquals(auth, DataStoreUserSessionPreferences(openStore(secondRun)).observeAuthInfo().first())
        secondRun.cancelAndJoin()
    }

    @Test
    fun `when only part of the session is stored then the user counts as signed out`() = runTest {
        val job = Job()
        val store = openStore(job)
        store.edit { it[stringPreferencesKey("user_id")] = "user_1" }

        assertNull(DataStoreUserSessionPreferences(store).observeAuthInfo().first())
        job.cancelAndJoin()
    }

    @Test
    fun `when profile setup is marked pending then it is read back until cleared`() = runTest {
        val job = Job()
        val session = DataStoreUserSessionPreferences(openStore(job))

        assertEquals(false, session.observeProfileSetupPending().first())
        session.setProfileSetupPending(true)
        assertEquals(true, session.observeProfileSetupPending().first())
        session.setProfileSetupPending(false)
        assertEquals(false, session.observeProfileSetupPending().first())
        job.cancelAndJoin()
    }

    @Test
    fun `when signing out then a pending profile setup is cleared too`() = runTest {
        val job = Job()
        val session = DataStoreUserSessionPreferences(openStore(job))
        session.setAuthInfo(auth)
        session.setProfileSetupPending(true)

        session.setAuthInfo(null)

        assertEquals(false, session.observeProfileSetupPending().first())
        job.cancelAndJoin()
    }
}
