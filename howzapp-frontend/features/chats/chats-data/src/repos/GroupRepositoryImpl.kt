package com.techullurgy.howzapp.feature.chats.data.repos

import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.chats.data.remote.GroupIconUploader
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupException
import com.techullurgy.howzapp.feature.chats.domain.api.repositories.GroupRepository
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

@Singleton
internal class GroupRepositoryImpl(
    @Provided private val conversationApi: ConversationApi,
    @Provided private val iconUploader: GroupIconUploader,
) : GroupRepository {

    override suspend fun createGroup(title: String, members: List<UserId>, iconFile: String?): Result<Conversation.Group> {
        val iconUrl = iconFile?.let { upload(it).getOrElse { error -> return Result.failure(error) } }
        return conversationApi.createGroup(title, members.map { it.id }, iconUrl).asGroup()
    }

    override suspend fun renameGroup(conversationId: String, title: String): Result<Conversation.Group> =
        conversationApi.updateGroup(conversationId, title = title, avatarUrl = null).asGroup()

    override suspend fun changeGroupIcon(conversationId: String, iconFile: String): Result<Conversation.Group> {
        val iconUrl = upload(iconFile).getOrElse { return Result.failure(it) }
        return conversationApi.updateGroup(conversationId, title = null, avatarUrl = iconUrl).asGroup()
    }

    override suspend fun addMember(conversationId: String, userId: UserId): Result<Unit> =
        conversationApi.addParticipant(conversationId, userId.id).mapFailure()

    override suspend fun removeMember(conversationId: String, userId: UserId): Result<Unit> =
        conversationApi.removeParticipant(conversationId, userId.id).mapFailure()

    override suspend fun setAdmin(conversationId: String, userId: UserId, admin: Boolean): Result<Unit> =
        conversationApi.setAdmin(conversationId, userId.id, admin).mapFailure()

    private suspend fun upload(iconFile: String): Result<String> = try {
        Result.success(iconUploader.upload(iconFile))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(GroupException(GroupError.UploadFailed, e))
    }

    private fun Result<Conversation>.asGroup(): Result<Conversation.Group> = mapFailure().mapCatching {
        it as? Conversation.Group ?: throw GroupException(GroupError.Unknown)
    }

    private fun <T> Result<T>.mapFailure(): Result<T> =
        exceptionOrNull()?.let { Result.failure(it.toGroupException()) } ?: this
}

/** A network failure as a [GroupException]: unreachable, not allowed, group full, refused or unknown. */
internal fun Throwable.toGroupException(): GroupException = when (this) {
    is GroupException -> this
    // 404: the group is gone or you are no longer in it, which for the user is "not allowed".
    is HttpException -> GroupException(
        when {
            status == 403 || status == 404 -> GroupError.NotAllowed
            status == 422 && body?.contains("group_full") == true -> GroupError.GroupFull
            status in 400..499 -> GroupError.Rejected
            else -> GroupError.Unknown
        },
        this
    )
    is IOException -> GroupException(GroupError.NoConnection, this)
    else -> GroupException(GroupError.Unknown, this)
}
