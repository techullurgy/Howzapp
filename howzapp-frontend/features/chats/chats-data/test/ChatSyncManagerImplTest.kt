package com.techullurgy.howzapp.feature.chats.data.sync

import com.techullurgy.howzapp.common.websocket.ClientToServer
import com.techullurgy.howzapp.common.websocket.ServerToClient
import com.techullurgy.howzapp.core.domain.AppConnectionState
import com.techullurgy.howzapp.infra.sync.api.SyncConnectionStatus
import com.techullurgy.howzapp.infra.sync.api.SyncManager
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ChatSyncManagerImplTest {

    @Test
    fun `when syncManager connectionStatus changes then maps to AppConnectionState`() = runTest {
        val externalScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val statusFlow = MutableStateFlow<SyncConnectionStatus>(SyncConnectionStatus.Disconnected)
        val syncManager = mock<SyncManager<ServerToClient, ClientToServer>> {
            every { connectionStatus } returns statusFlow
            every { incomingFlow } returns MutableSharedFlow()
        }

        val chatSyncManager = ChatSyncManagerImpl(syncManager, externalScope)
        val collectJob = chatSyncManager.connectionState.launchIn(externalScope)
        runCurrent()
        assertEquals(AppConnectionState.Disconnected, chatSyncManager.connectionState.value)

        statusFlow.value = SyncConnectionStatus.Connecting
        runCurrent()
        assertEquals(AppConnectionState.Connecting, chatSyncManager.connectionState.value)

        statusFlow.value = SyncConnectionStatus.Connected
        runCurrent()
        assertEquals(AppConnectionState.Connected, chatSyncManager.connectionState.value)

        collectJob.cancel()
        externalScope.cancel()
    }
}
