package com.techullurgy.howzapp.feature.chats.domain.api.repositories

import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId

/**
 * Group changes on the server. Every call fails its [Result] with a
 * [com.techullurgy.howzapp.feature.chats.domain.api.models.GroupException]; none stores anything (the use cases store
 * the group afterwards, its members first).
 */
interface GroupRepository {
    /** Creates a group with the signed-in user (admin) and [members]; [iconFile] is uploaded first. */
    suspend fun createGroup(title: String, members: List<UserId>, iconFile: String?): Result<Conversation.Group>

    suspend fun renameGroup(conversationId: String, title: String): Result<Conversation.Group>

    /** Uploads [iconFile] and makes it the group's photo. */
    suspend fun changeGroupIcon(conversationId: String, iconFile: String): Result<Conversation.Group>

    suspend fun addMember(conversationId: String, userId: UserId): Result<Unit>

    /** An admin removes [userId]; the signed-in user removing themself leaves the group. */
    suspend fun removeMember(conversationId: String, userId: UserId): Result<Unit>

    suspend fun setAdmin(conversationId: String, userId: UserId, admin: Boolean): Result<Unit>
}
