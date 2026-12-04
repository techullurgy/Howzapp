package com.techullurgy.howzapp.infra.sync.impl

import com.techullurgy.howzapp.common.websocket.ClientToServer
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.core.network.system.SystemNetworkObserver
import com.techullurgy.howzapp.core.network.system.SystemNetworkState
import com.techullurgy.howzapp.core.network.websockets.WebSocketConnectionStatus
import com.techullurgy.howzapp.core.network.websockets.WebSocketManager
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import com.techullurgy.howzapp.infra.sync.api.SyncConnectionStatus
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SyncManagerImplTest {

    private val authInfo = AuthInfo(id = "u1", accessToken = "acc", refreshToken = "ref")

    @Test
    fun `when authenticated and network connected then connects websocket eagerly without external collectors`() = runTest {
        val authFlow = MutableStateFlow<AuthInfo?>(authInfo)
        val networkFlow = MutableStateFlow<SystemNetworkState>(SystemNetworkState.Connected)
        val wsStatus = MutableStateFlow<WebSocketConnectionStatus>(WebSocketConnectionStatus.Disconnected)
        val wsIncoming = MutableSharedFlow<ServerToClient>()

        val sessionPrefs = mock<UserSessionPreferences> {
            every { observeAuthInfo() } returns authFlow
        }
        val networkObserver = mock<SystemNetworkObserver> {
            every { networkState } returns networkFlow
        }
        val wsManager = mock<WebSocketManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns wsStatus
            every { connectAndObserve(any()) } calls {
                wsStatus.value = WebSocketConnectionStatus.Connected
                wsIncoming
            }
        }

        val syncManager = SyncManagerImpl(
            sessionPreferences = sessionPrefs,
            systemNetworkObserver = networkObserver,
            externalScope = backgroundScope,
            webSocketManager = wsManager
        )

        runCurrent()
        verify(VerifyMode.exactly(1)) { wsManager.connectAndObserve(any()) }
        assertEquals(SyncConnectionStatus.Connected, syncManager.connectionStatus.value)
        assertTrue(wsIncoming.subscriptionCount.value > 0)
    }

    @Test
    fun `when unauthenticated or network disconnected then does not connect websocket`() = runTest {
        val authFlow = MutableStateFlow<AuthInfo?>(null)
        val networkFlow = MutableStateFlow<SystemNetworkState>(SystemNetworkState.NotConnected)
        val wsStatus = MutableStateFlow<WebSocketConnectionStatus>(WebSocketConnectionStatus.Disconnected)

        val sessionPrefs = mock<UserSessionPreferences> {
            every { observeAuthInfo() } returns authFlow
        }
        val networkObserver = mock<SystemNetworkObserver> {
            every { networkState } returns networkFlow
        }
        val wsManager = mock<WebSocketManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns wsStatus
        }

        val syncManager = SyncManagerImpl(
            sessionPreferences = sessionPrefs,
            systemNetworkObserver = networkObserver,
            externalScope = backgroundScope,
            webSocketManager = wsManager
        )

        runCurrent()
        verify(VerifyMode.not) { wsManager.connectAndObserve(any()) }
        assertEquals(SyncConnectionStatus.Disconnected, syncManager.connectionStatus.value)
    }

    @Test
    fun `when websocket drops unexpectedly while online then reconnects automatically with backoff`() = runTest {
        val authFlow = MutableStateFlow<AuthInfo?>(authInfo)
        val networkFlow = MutableStateFlow<SystemNetworkState>(SystemNetworkState.Connected)
        val wsStatus = MutableStateFlow<WebSocketConnectionStatus>(WebSocketConnectionStatus.Disconnected)
        var collectAttempts = 0

        val sessionPrefs = mock<UserSessionPreferences> {
            every { observeAuthInfo() } returns authFlow
        }
        val networkObserver = mock<SystemNetworkObserver> {
            every { networkState } returns networkFlow
        }
        val wsManager = mock<WebSocketManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns wsStatus
            every { connectAndObserve(any()) } calls {
                flow<ServerToClient> {
                    collectAttempts++
                    if (collectAttempts == 1) {
                        throw RuntimeException("Socket dropped")
                    }
                    wsStatus.value = WebSocketConnectionStatus.Connected
                    awaitCancellation()
                }
            }
        }

        val syncManager = SyncManagerImpl(
            sessionPreferences = sessionPrefs,
            systemNetworkObserver = networkObserver,
            externalScope = backgroundScope,
            webSocketManager = wsManager
        )

        runCurrent()
        assertEquals(1, collectAttempts)

        // Backoff on attempt 0 is 1 second (1L shl 0)
        advanceTimeBy(1_100)
        runCurrent()
        assertTrue(collectAttempts >= 2)
        assertEquals(SyncConnectionStatus.Connected, syncManager.connectionStatus.value)
    }

    @Test
    fun `when retry is called while online then reconnects websocket`() = runTest {
        val authFlow = MutableStateFlow<AuthInfo?>(authInfo)
        val networkFlow = MutableStateFlow<SystemNetworkState>(SystemNetworkState.Connected)
        val wsStatus = MutableStateFlow<WebSocketConnectionStatus>(WebSocketConnectionStatus.Disconnected)
        var connectAttempts = 0

        val sessionPrefs = mock<UserSessionPreferences> {
            every { observeAuthInfo() } returns authFlow
        }
        val networkObserver = mock<SystemNetworkObserver> {
            every { networkState } returns networkFlow
        }
        val wsManager = mock<WebSocketManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns wsStatus
            every { connectAndObserve(any()) } calls {
                connectAttempts++
                flow { awaitCancellation() }
            }
        }

        val syncManager = SyncManagerImpl(
            sessionPreferences = sessionPrefs,
            systemNetworkObserver = networkObserver,
            externalScope = backgroundScope,
            webSocketManager = wsManager
        )

        runCurrent()
        assertEquals(1, connectAttempts)

        syncManager.retry()
        runCurrent()
        assertEquals(2, connectAttempts)
    }
}
