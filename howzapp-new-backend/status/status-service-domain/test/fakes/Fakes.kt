package com.techullurgy.howzapp.server.status.domain.fakes

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.platform.domain.IdGenerator
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.status.domain.model.Status
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusNotification
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import com.techullurgy.howzapp.server.status.domain.port.ContactGraph
import com.techullurgy.howzapp.server.status.domain.port.StatusNotifier
import com.techullurgy.howzapp.server.status.domain.port.StatusRepository
import com.techullurgy.howzapp.server.status.domain.port.ViewRepository
import java.time.Duration
import java.time.Instant

class MutableClock(var instant: Instant = Instant.parse("2026-01-01T00:00:00Z")) : Clock {
    override fun now(): Instant = instant
    fun advance(by: Duration) {
        instant += by
    }
}

class SequentialIds : IdGenerator {
    private var next = 0
    override fun newId() = "s${++next}"
}

class InMemoryStatuses : StatusRepository {
    val byId = linkedMapOf<StatusId, Status>()
    val views = mutableListOf<StatusView>()

    override suspend fun insert(status: Status): Boolean {
        if (findByBatch(status.owner, status.localBatchId) != null) return false
        byId[status.id] = status
        return true
    }

    override suspend fun findById(id: StatusId) = byId[id]

    override suspend fun findByBatch(owner: UserId, localBatchId: String) =
        byId.values.firstOrNull { it.owner == owner && it.localBatchId == localBatchId }

    override suspend fun feed(owners: Set<UserId>, since: Instant, now: Instant, limit: Int) =
        byId.values.filter { it.owner in owners && it.createdAt.isAfter(since) && it.isActive(now) }.sortedBy { it.createdAt }.take(limit)

    override suspend fun delete(id: StatusId) {
        byId.remove(id)
        views.removeIf { it.statusId == id }
    }

    override suspend fun deleteExpiredBefore(cutoff: Instant, limit: Int): Int {
        val expired = byId.values.filter { it.expiresAt.isBefore(cutoff) }.take(limit)
        expired.forEach { delete(it.id) }
        return expired.size
    }
}

class InMemoryViews(private val statuses: InMemoryStatuses) : ViewRepository {
    override suspend fun addIfAbsent(view: StatusView): Boolean {
        if (statuses.views.any { it.statusId == view.statusId && it.viewer == view.viewer }) return false
        statuses.views += view
        return true
    }

    override suspend fun viewersOf(id: StatusId) = statuses.views.filter { it.statusId == id }.sortedBy { it.viewedAt }
}

class InMemoryContacts : ContactGraph {
    val pairs = linkedSetOf<Pair<UserId, UserId>>()

    override suspend fun add(owner: UserId, contact: UserId) {
        pairs += owner to contact
    }

    override suspend fun remove(owner: UserId, contact: UserId) {
        pairs -= owner to contact
    }

    override suspend fun mutualContactsOf(userId: UserId) =
        pairs.filter { it.first == userId && (it.second to userId) in pairs }.map { it.second }.toSet()

    override suspend fun areMutual(a: UserId, b: UserId) = (a to b) in pairs && (b to a) in pairs

    suspend fun mutual(a: UserId, b: UserId) {
        add(a, b)
        add(b, a)
    }
}

class RecordingNotifier : StatusNotifier {
    val sent = mutableListOf<StatusNotification>()
    override suspend fun notify(notifications: List<StatusNotification>) {
        sent += notifications
    }
    fun take(): List<StatusNotification> = sent.toList().also { sent.clear() }
}

val ANN = UserId("ann")
val BOB = UserId("bob")
val CID = UserId("cid")
val DAN = UserId("dan")
