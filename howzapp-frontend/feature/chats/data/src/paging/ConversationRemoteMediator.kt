package com.techullurgy.howzapp.feature.chats.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity
import kotlin.time.Clock

@OptIn(ExperimentalPagingApi::class)
internal class ConversationRemoteMediator(
    private val conversationId: String,
    private val conversationApi: ConversationApi,
    private val conversationLocalRepository: ConversationLocalRepository,
    private val database: Database
) : RemoteMediator<Int, ConversationMessageEntity>() {

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, ConversationMessageEntity>
    ): MediatorResult {
        return try {
            when (loadType) {
                LoadType.PREPEND -> {
                    // New messages arrive exclusively via WebSocket / Sync
                    MediatorResult.Success(endOfPaginationReached = true)
                }

                LoadType.REFRESH -> {
                    // Only invoked when DB is empty (LAUNCH_INITIAL_REFRESH) or explicitly refreshed
                    val anchorTimestamp = state.firstItemOrNull()?.createdAt?.toEpochMilliseconds()
                        ?: Clock.System.now().toEpochMilliseconds()

                    val response = conversationApi.getMessagesBefore(
                        conversationId = conversationId,
                        loadKey = anchorTimestamp,
                        loadSize = state.config.initialLoadSize
                    )

                    database.withWriteTransaction {
                        conversationLocalRepository.saveMessages(
                            response.history.map { it.toConversationMessage() }
                        )
                    }

                    val endReached = response.history.isEmpty() || response.history.any { it.seqNo == 1L }
                    MediatorResult.Success(endOfPaginationReached = endReached)
                }

                LoadType.APPEND -> {
                    val lastItem = state.lastItemOrNull()
                        ?: return MediatorResult.Success(endOfPaginationReached = true)

                    val response = conversationApi.getMessagesBefore(
                        conversationId = conversationId,
                        loadKey = lastItem.createdAt.toEpochMilliseconds(),
                        loadSize = state.config.pageSize
                    )

                    database.withWriteTransaction {
                        conversationLocalRepository.saveMessages(
                            response.history.map { it.toConversationMessage() }
                        )
                    }

                    val endReached = response.history.isEmpty() || response.history.any { it.seqNo == 1L }
                    MediatorResult.Success(endOfPaginationReached = endReached)
                }
            }
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

    override suspend fun initialize(): InitializeAction {
        return if (conversationLocalRepository.hasMessages(conversationId)) {
            InitializeAction.SKIP_INITIAL_REFRESH
        } else {
            InitializeAction.LAUNCH_INITIAL_REFRESH
        }
    }
}
