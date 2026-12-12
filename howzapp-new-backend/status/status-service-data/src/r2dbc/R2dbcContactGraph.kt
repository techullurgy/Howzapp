package com.techullurgy.howzapp.server.status.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.long
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.status.domain.port.ContactGraph
import kotlinx.coroutines.flow.toSet
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOne
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcContactGraph(private val db: DatabaseClient) : ContactGraph {

    override suspend fun add(owner: UserId, contact: UserId) {
        db.sql("INSERT INTO contacts (owner_id, contact_id) VALUES (:owner, :contact) ON CONFLICT DO NOTHING")
            .bind("owner", owner.value).bind("contact", contact.value).await()
    }

    override suspend fun remove(owner: UserId, contact: UserId) {
        db.sql("DELETE FROM contacts WHERE owner_id = :owner AND contact_id = :contact")
            .bind("owner", owner.value).bind("contact", contact.value).await()
    }

    override suspend fun mutualContactsOf(userId: UserId): Set<UserId> =
        db.sql(
            """
            SELECT mine.contact_id FROM contacts mine
            JOIN contacts theirs ON theirs.owner_id = mine.contact_id AND theirs.contact_id = mine.owner_id
            WHERE mine.owner_id = :user
            """.trimIndent(),
        )
            .bind("user", userId.value).map { row -> UserId(row.string("contact_id")) }.flow().toSet()

    override suspend fun areMutual(a: UserId, b: UserId): Boolean =
        db.sql(
            """
            SELECT COUNT(*) AS n FROM contacts
            WHERE (owner_id = :a AND contact_id = :b) OR (owner_id = :b AND contact_id = :a)
            """.trimIndent(),
        )
            .bind("a", a.value).bind("b", b.value).map { row -> row.long("n") }.awaitOne() == 2L
}
