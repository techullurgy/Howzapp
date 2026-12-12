package com.techullurgy.howzapp.server.user.domain.port

import com.techullurgy.howzapp.server.platform.domain.UserId
import java.time.Instant

/** Contact lists: `owner` has `contact` in their list (one-directional). */
interface ContactRepository {
    suspend fun contactsOf(owner: UserId): List<UserId>

    /** The users that have [contact] in their list. */
    suspend fun ownersOf(contact: UserId): List<UserId>

    /** Which of [owners] have [contact] in their list (for privacy checks over many users at once). */
    suspend fun ownersAmongHaving(owners: Collection<UserId>, contact: UserId): Set<UserId>

    /** Returns false if it was already there. */
    suspend fun add(owner: UserId, contact: UserId, at: Instant): Boolean

    /** Returns false if it was not there. */
    suspend fun remove(owner: UserId, contact: UserId): Boolean
}
