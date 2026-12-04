package com.techullurgy.howzapp.server.user.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.Actor
import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.user.domain.CannotAddSelf
import com.techullurgy.howzapp.server.user.domain.ContactNotFound
import com.techullurgy.howzapp.server.user.domain.InvalidContactRequest
import com.techullurgy.howzapp.server.user.domain.model.Notification
import com.techullurgy.howzapp.server.user.domain.model.UserView
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import com.techullurgy.howzapp.server.user.domain.port.UserEventPublisher
import com.techullurgy.howzapp.server.user.domain.port.UserNotifier
import com.techullurgy.howzapp.server.user.domain.port.UserRepository
import org.springframework.stereotype.Service

/** Adding and removing contacts. Each change syncs the requester's devices and is announced to other services. */
@Service
class ContactService(
    private val users: UserRepository,
    private val contacts: ContactRepository,
    private val directory: UserDirectory,
    private val notifier: UserNotifier,
    private val events: UserEventPublisher,
    private val clock: Clock,
) {

    /** Adds the user with [phone] or [userId] (exactly one) and returns them as the requester sees them. */
    suspend fun add(actor: Actor, phone: String?, userId: UserId?): UserView {
        if ((phone == null) == (userId == null)) throw InvalidContactRequest()
        val target = (userId?.let { users.findById(it) } ?: phone?.let { users.findByPhone(it.trim()) }) ?: throw ContactNotFound()
        if (target.userId == actor.userId) throw CannotAddSelf()
        val now = clock.now()
        if (contacts.add(actor.userId, target.userId, now)) {
            events.contactAdded(actor.userId, target.userId, now)
            notifier.notify(listOf(Notification(actor.userId, Notification.Payload.ContactsChanged)))
        }
        return directory.viewsFor(actor, listOf(target.userId)).single()
    }

    /** Removing someone who is not a contact does nothing. */
    suspend fun remove(actor: Actor, contact: UserId) {
        val now = clock.now()
        if (contacts.remove(actor.userId, contact)) {
            events.contactRemoved(actor.userId, contact, now)
            notifier.notify(listOf(Notification(actor.userId, Notification.Payload.ContactsChanged)))
        }
    }
}
