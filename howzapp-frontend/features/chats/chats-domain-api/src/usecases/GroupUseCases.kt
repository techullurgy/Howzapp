package com.techullurgy.howzapp.feature.chats.domain.api.usecases

import com.techullurgy.howzapp.feature.chats.domain.api.models.CreateGroupResult
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupResult
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/**
 * Creates a group with the signed-in user as its admin and stores it (members first), so it can be opened at once.
 * [title] is trimmed and must be 1..100 characters, [members] 1..255 other users.
 */
interface CreateGroupUseCase {
    suspend operator fun invoke(title: String, members: List<UserId>, iconFile: String? = null): CreateGroupResult
}

/** Changes a group's name or photo (admins) and stores the result. */
interface EditGroupUseCase {
    suspend fun rename(conversationId: String, title: String): GroupResult
    suspend fun changeIcon(conversationId: String, iconFile: String): GroupResult
}

/**
 * Members and admins of a group. Each change is made on the server, then the group is fetched again and stored, so
 * the screens follow it (the system message about it arrives with the next sync).
 */
interface ManageGroupMembersUseCase {
    /** Adds [userIds] one by one; stops at the first failure (the ones added before stay added). */
    suspend fun add(conversationId: String, userIds: List<UserId>): GroupResult
    suspend fun remove(conversationId: String, userId: UserId): GroupResult
    suspend fun setAdmin(conversationId: String, userId: UserId, admin: Boolean): GroupResult

    /** The signed-in user leaves; the stored group drops them, so it shows they are no longer a member. */
    suspend fun leave(conversationId: String): GroupResult
}
