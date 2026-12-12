package com.techullurgy.howzapp.server.user.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import com.techullurgy.howzapp.server.user.domain.port.ContactRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.toSet
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class R2dbcContactRepository(private val db: DatabaseClient) : ContactRepository {

    override suspend fun contactsOf(owner: UserId): List<UserId> =
        db.sql("SELECT contact_id FROM contacts WHERE owner_id = :owner ORDER BY added_at, contact_id")
            .bind("owner", owner.value)
            .map { row -> UserId(row.string("contact_id")) }
            .flow().toList()

    override suspend fun ownersOf(contact: UserId): List<UserId> =
        db.sql("SELECT owner_id FROM contacts WHERE contact_id = :contact ORDER BY owner_id")
            .bind("contact", contact.value)
            .map { row -> UserId(row.string("owner_id")) }
            .flow().toList()

    override suspend fun ownersAmongHaving(owners: Collection<UserId>, contact: UserId): Set<UserId> {
        if (owners.isEmpty()) return emptySet()
        return db.sql("SELECT owner_id FROM contacts WHERE contact_id = :contact AND owner_id IN (:owners)")
            .bind("contact", contact.value)
            .bind("owners", owners.map(UserId::value).distinct())
            .map { row -> UserId(row.string("owner_id")) }
            .flow().toSet()
    }

    override suspend fun add(owner: UserId, contact: UserId, at: Instant): Boolean =
        db.sql("INSERT INTO contacts (owner_id, contact_id, added_at) VALUES (:owner, :contact, :at) ON CONFLICT DO NOTHING")
            .bind("owner", owner.value)
            .bind("contact", contact.value)
            .bind("at", at.toDb())
            .fetch().awaitRowsUpdated() == 1L

    override suspend fun remove(owner: UserId, contact: UserId): Boolean =
        db.sql("DELETE FROM contacts WHERE owner_id = :owner AND contact_id = :contact")
            .bind("owner", owner.value)
            .bind("contact", contact.value)
            .fetch().awaitRowsUpdated() == 1L
}
