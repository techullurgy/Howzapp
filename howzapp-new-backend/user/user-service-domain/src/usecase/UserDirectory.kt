package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.TooManyUsersRequested
import com.techullurgy.howzapp.server.user.domain.model.User
import com.techullurgy.howzapp.server.user.domain.model.UserView
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import org.springframework.stereotype.Service

/** Looking users up, each as the requester may see them. */
@Service
class UserDirectory(
    private val users: UserRepository,
    private val contacts: ContactRepository,
) {

    /** The requester's contact list. */
    suspend fun contacts(actor: Actor): List<UserView> = viewsFor(actor, contacts.contactsOf(actor.userId))

    /** The users among [userIds] that exist; unknown ids are left out. */
    suspend fun query(actor: Actor, userIds: List<UserId>): List<UserView> {
        val distinct = userIds.distinct()
        if (distinct.size > MAX_QUERY) throw TooManyUsersRequested(MAX_QUERY)
        return viewsFor(actor, distinct)
    }

    internal suspend fun viewsFor(actor: Actor, userIds: List<UserId>): List<UserView> {
        if (userIds.isEmpty()) return emptyList()
        val found = users.findByIds(userIds).associateBy(User::userId)
        val ownersKnowingViewer = contacts.ownersAmongHaving(found.keys, actor.userId)
        return userIds.mapNotNull { id -> found[id]?.viewFor(actor.userId, id in ownersKnowingViewer) }
    }

    companion object {
        const val MAX_QUERY = 500
    }
}
