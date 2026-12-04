package com.techullurgy.howzapp.server.status.domain.usecase

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.status.domain.model.StatusEvent
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import com.techullurgy.howzapp.server.status.domain.port.ContactGraph
import com.techullurgy.howzapp.server.status.domain.port.StatusNotifier
import org.springframework.stereotype.Service

/**
 * Keeps [ContactGraph] in step with the user service's contact events (idempotent: replays change nothing). When two
 * users become (or stop being) mutual contacts, both see a different set of statuses: both get a sync trigger.
 */
@Service
class ContactProjection(private val contacts: ContactGraph, private val notifier: StatusNotifier) {

    suspend fun contactAdded(owner: UserId, contact: UserId) {
        if (owner == contact) return
        val wasMutual = contacts.areMutual(owner, contact)
        contacts.add(owner, contact)
        if (!wasMutual && contacts.areMutual(owner, contact)) notifyBoth(owner, contact)
    }

    suspend fun contactRemoved(owner: UserId, contact: UserId) {
        val wasMutual = contacts.areMutual(owner, contact)
        contacts.remove(owner, contact)
        if (wasMutual) notifyBoth(owner, contact)
    }

    private suspend fun notifyBoth(a: UserId, b: UserId) =
        notifier.notify(listOf(StatusNotification(a, StatusEvent.SyncTrigger), StatusNotification(b, StatusEvent.SyncTrigger)))
}
