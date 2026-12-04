package com.techullurgy.howzapp.feature.chats.data.paging

import com.techullurgy.howzapp.feature.chats.domain.api.models.ConversationMessage
import com.techullurgy.howzapp.feature.chats.domain.api.models.referencedUserIds
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import androidx.paging.ExperimentalPagingApi
import kotlinx.coroutines.CancellationException
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.techullurgy.howzapp.core.database.Database
import com.techullurgy.howzapp.feature.chats.data.mappers.toConversationMessage
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.db.entities.ConversationMessageEntity

@OptIn(ExperimentalPagingApi::class)
internal class ConversationRemoteMediator(
    private val conversationId: String,
    private val conversationApi: ConversationApi,
    private val conversationLocalRepository: ConversationLocalRepository,
    private val database: Database,
    /** Stores the users the loaded messages name (senders, reactions, voters), so their names show. */
    private val resolveUsers: suspend (List<UserId>) -> Unit = {},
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
                    // Only invoked when DB is empty (LAUNCH_INITIAL_REFRESH) or explicitly refreshed:
                    // load the newest page.
                    val response = conversationApi.getMessagesBefore(
                        conversationId = conversationId,
                        beforeSeqNo = ConversationApi.LATEST_SEQ_NO,
                        loadSize = state.config.initialLoadSize
                    ).getOrThrow()

                    saveHistory(response.history.map { it.toConversationMessage() })

                    val endReached = response.history.isEmpty() || response.history.any { it.seqNo == 1L }
                    MediatorResult.Success(endOfPaginationReached = endReached)
                }

                LoadType.APPEND -> {
                    val lastItem = state.lastItemOrNull()
                        ?: return MediatorResult.Success(endOfPaginationReached = true)

                    val response = conversationApi.getMessagesBefore(
                        conversationId = conversationId,
                        beforeSeqNo = lastItem.seqNo,
                        loadSize = state.config.pageSize
                    ).getOrThrow()

                    saveHistory(response.history.map { it.toConversationMessage() })

                    val endReached = response.history.isEmpty() || response.history.any { it.seqNo == 1L }
                    MediatorResult.Success(endOfPaginationReached = endReached)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

    private suspend fun saveHistory(messages: List<ConversationMessage>) {
        // Best effort, outside the transaction: a name that can't be fetched now is looked up again later.
        resolveUsers(messages.flatMap { it.referencedUserIds() }.distinct())
        database.withWriteTransaction {
            conversationLocalRepository.saveMessages(messages)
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
