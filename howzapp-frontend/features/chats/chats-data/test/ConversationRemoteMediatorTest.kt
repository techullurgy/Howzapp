package com.techullurgy.howzapp.feature.chats.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.techullurgy.howzapp.common.dto.MessageContentDto
import com.techullurgy.howzapp.common.dto.MessageDeliveryStatusDto
import com.techullurgy.howzapp.common.dto.MessageDto
import com.techullurgy.howzapp.common.responses.MessageHistoryResponse
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.paging.ConversationRemoteMediator
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationRepositoryImpl
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import com.techullurgy.howzapp.feature.chats.db.models.MessageContentStored
import com.techullurgy.howzapp.feature.chats.db.models.MessageReactionsStored
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalPagingApi::class)
class ConversationRemoteMediatorTest {

    private val conversationId = "conv_1"

    private fun fakeDatabase(): Database = mock<Database> {
        everySuspend { withWriteTransaction<Unit>(any()) } calls { scope ->
            @Suppress("UNCHECKED_CAST")
            val block = scope.args[0] as suspend () -> Unit
            block()
        }
    }

    private fun fakeEntity(seqNo: Long, timestampMs: Long) = ConversationMessageEntity(
        id = "msg_$seqNo",
        conversation = conversationId,
        seqNo = seqNo,
        createdAt = Instant.fromEpochMilliseconds(timestampMs),
        updatedAt = Instant.fromEpochMilliseconds(timestampMs),
        senderId = "user_1",
        content = MessageContentStored.TextMessageStored("Msg $seqNo"),
        status = null,
        reactions = MessageReactionsStored(emptyList()),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false,
        isRead = true
    )

    private fun fakeDto(seqNo: Long, timestampMs: Long) = MessageDto(
        messageId = "msg_$seqNo",
        conversationId = conversationId,
        seqNo = seqNo,
        senderId = "user_1",
        content = MessageContentDto.TextMessageDto("Msg $seqNo"),
        timestamp = timestampMs,
        reactions = emptyList(),
        replyTo = null,
        forwarded = false,
        edited = false,
        starred = false,
        deleted = false,
        status = MessageDeliveryStatusDto.DELIVERED,
        isRead = null
    )

    private fun emptyPagingState(
        pages: List<androidx.paging.PagingSource.LoadResult.Page<Int, ConversationMessageEntity>> = emptyList()
    ) = PagingState(
        pages = pages,
        anchorPosition = null,
        config = PagingConfig(pageSize = 60, initialLoadSize = 60, enablePlaceholders = false),
        leadingPlaceholderCount = 0
    )

    @Test
    fun `when local db has messages then initialize returns SKIP_INITIAL_REFRESH`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { hasMessages(conversationId) } returns true
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = mock(),
            conversationLocalRepository = localRepo,
            database = fakeDatabase()
        )

        val action = mediator.initialize()
        assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, action)
    }

    @Test
    fun `when local db is empty then initialize returns LAUNCH_INITIAL_REFRESH`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { hasMessages(conversationId) } returns false
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = mock(),
            conversationLocalRepository = localRepo,
            database = fakeDatabase()
        )

        val action = mediator.initialize()
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, action)
    }

    @Test
    fun `when prepend is triggered then always returns endOfPaginationReached true because new messages arrive via websocket`() = runTest {
        val api = mock<ConversationApi>()
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = mock(),
            database = fakeDatabase()
        )

        val result = mediator.load(LoadType.PREPEND, emptyPagingState())
        assertTrue(result is RemoteMediator.MediatorResult.Success)
        assertTrue(result.endOfPaginationReached)
    }

    @Test
    fun `when refresh is triggered on empty db then fetches latest page and saves in transaction`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(conversationId, ConversationApi.LATEST_SEQ_NO, 60) } returns Result.success(
                MessageHistoryResponse(
                    conversationId = conversationId,
                    history = listOf(fakeDto(seqNo = 100L, timestampMs = 100_000L))
                )
            )
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = localRepo,
            database = fakeDatabase()
        )

        val result = mediator.load(LoadType.REFRESH, emptyPagingState())
        assertTrue(result is RemoteMediator.MediatorResult.Success)
        assertFalse(result.endOfPaginationReached)
        verifySuspend { localRepo.saveMessages(any()) }
    }

    @Test
    fun `when a history page is saved then the users it names are looked up first`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(conversationId, ConversationApi.LATEST_SEQ_NO, 60) } returns Result.success(
                MessageHistoryResponse(conversationId, listOf(fakeDto(seqNo = 100L, timestampMs = 100_000L)))
            )
        }
        val users = NoUserLookup()
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = localRepo,
            database = fakeDatabase(),
            resolveUsers = { users(it) }
        )

        mediator.load(LoadType.REFRESH, emptyPagingState())

        assertEquals(listOf(fakeDto(seqNo = 100L, timestampMs = 100_000L).senderId), users.requested.single().map { it.id })
    }

    @Test
    fun `when append reaches seqNo 1 or empty history then returns endOfPaginationReached true`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            // Pages older than the oldest loaded item (seqNo 10).
            everySuspend { getMessagesBefore(conversationId, 10L, 60) } returns Result.success(
                MessageHistoryResponse(
                    conversationId = conversationId,
                    history = listOf(fakeDto(seqNo = 1L, timestampMs = 10_000L))
                )
            )
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = localRepo,
            database = fakeDatabase()
        )
        val stateWithOldest = emptyPagingState(
            pages = listOf(
                androidx.paging.PagingSource.LoadResult.Page(
                    data = listOf(fakeEntity(seqNo = 10L, timestampMs = 50_000L)),
                    prevKey = null,
                    nextKey = 1
                )
            )
        )

        val result = mediator.load(LoadType.APPEND, stateWithOldest)
        assertTrue(result is RemoteMediator.MediatorResult.Success)
        assertTrue(result.endOfPaginationReached)
    }

    @Test
    fun `when resolveMessageOffset targets uncached older message then fetches continuously from oldest local message with no gap`() = runTest {
        var callCount = 0
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { getMessageOffset(conversationId, "msg_5") } calls {
                if (callCount >= 2) 95 else null
            }
            everySuspend { getOldestSeqNo(conversationId) } returns 90L
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(conversationId, 90L, 60) } calls {
                callCount++
                Result.success(
                    MessageHistoryResponse(
                        conversationId = conversationId,
                        history = listOf(fakeDto(seqNo = 50L, timestampMs = 50_000L))
                    )
                )
            }
            everySuspend { getMessagesBefore(conversationId, 50L, 60) } calls {
                callCount++
                Result.success(
                    MessageHistoryResponse(
                        conversationId = conversationId,
                        history = listOf(fakeDto(seqNo = 5L, timestampMs = 5_000L))
                    )
                )
            }
        }

        val repo = ConversationRepositoryImpl(
            conversationLocalRepository = localRepo,
            conversationApi = api,
            database = fakeDatabase(),
            resolveUsersUseCase = NoUserLookup()
        )

        val offset = repo.resolveMessageOffset(conversationId, "msg_5")
        assertEquals(95, offset)
        verifySuspend(VerifyMode.exactly(2)) { localRepo.saveMessages(any()) }
    }

    @Test
    fun `when append receives empty history then returns endOfPaginationReached true`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(conversationId, 10L, 60) } returns Result.success(
                MessageHistoryResponse(
                    conversationId = conversationId,
                    history = emptyList()
                )
            )
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = localRepo,
            database = fakeDatabase()
        )
        val stateWithOldest = emptyPagingState(
            pages = listOf(
                androidx.paging.PagingSource.LoadResult.Page(
                    data = listOf(
                        fakeEntity(seqNo = 20L, timestampMs = 80_000L),
                        fakeEntity(seqNo = 10L, timestampMs = 50_000L)
                    ),
                    prevKey = null,
                    nextKey = 2
                )
            )
        )

        val result = mediator.load(LoadType.APPEND, stateWithOldest)
        assertTrue(result is RemoteMediator.MediatorResult.Success)
        assertTrue(result.endOfPaginationReached)
    }

    @Test
    fun `when api fails then remoteMediator returns MediatorResult Error`() = runTest {
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(any(), any(), any()) } returns
                Result.failure(RuntimeException("Network offline"))
        }
        val mediator = ConversationRemoteMediator(
            conversationId = conversationId,
            conversationApi = api,
            conversationLocalRepository = mock(),
            database = fakeDatabase()
        )

        val result = mediator.load(LoadType.REFRESH, emptyPagingState())
        assertTrue(result is RemoteMediator.MediatorResult.Error)
        assertEquals("Network offline", result.throwable.message)
    }

    @Test
    fun `when resolveMessageOffset finds message in local db then does not call api`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { getMessageOffset(conversationId, "msg_42") } returns 12
        }
        val api = mock<ConversationApi>()
        val repo = ConversationRepositoryImpl(
            conversationLocalRepository = localRepo,
            conversationApi = api,
            database = fakeDatabase(),
            resolveUsersUseCase = NoUserLookup()
        )

        val offset = repo.resolveMessageOffset(conversationId, "msg_42")
        assertEquals(12, offset)
    }

    @Test
    fun `when resolveMessageOffset reaches seqNo 1 without finding message then returns null`() = runTest {
        val localRepo = mock<ConversationLocalRepository> {
            everySuspend { getMessageOffset(conversationId, "missing_msg") } returns null
            everySuspend { getOldestSeqNo(conversationId) } returns 50L
            everySuspend { saveMessages(any()) } returns Unit
        }
        val api = mock<ConversationApi> {
            everySuspend { getMessagesBefore(conversationId, 50L, 60) } returns Result.success(
                MessageHistoryResponse(
                    conversationId = conversationId,
                    history = listOf(fakeDto(seqNo = 1L, timestampMs = 1_000L))
                )
            )
        }
        val repo = ConversationRepositoryImpl(
            conversationLocalRepository = localRepo,
            conversationApi = api,
            database = fakeDatabase(),
            resolveUsersUseCase = NoUserLookup()
        )

        val offset = repo.resolveMessageOffset(conversationId, "missing_msg")
        assertNull(offset)
    }
}
