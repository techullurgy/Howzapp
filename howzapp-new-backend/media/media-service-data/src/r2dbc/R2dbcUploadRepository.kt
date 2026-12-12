package com.techullurgy.howzapp.server.media.data.r2dbc

import com.techullurgy.howzapp.server.media.domain.model.Upload
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.media.domain.port.UploadRepository
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.instantOrNull
import com.techullurgy.howzapp.server.platform.r2dbc.long
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import io.r2dbc.spi.Readable
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.await
import org.springframework.r2dbc.core.awaitOne
import org.springframework.r2dbc.core.awaitOneOrNull
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
class R2dbcUploadRepository(private val db: DatabaseClient) : UploadRepository {

    override suspend fun insert(upload: Upload) {
        db.sql(
            """
            INSERT INTO uploads (upload_id, owner_id, size_bytes, created_at, expires_at)
            VALUES (:id, :owner, :size, :createdAt, :expiresAt)
            """.trimIndent(),
        )
            .bind("id", upload.id.value).bind("owner", upload.owner.value).bind("size", upload.sizeBytes)
            .bind("createdAt", upload.createdAt.toDb()).bind("expiresAt", upload.expiresAt.toDb())
            .await()
    }

    override suspend fun findById(id: UploadId): Upload? =
        db.sql("$SELECT WHERE upload_id = :id").bind("id", id.value).map(::toUpload).awaitOneOrNull()

    override suspend fun markCommitted(id: UploadId, at: Instant): Boolean =
        db.sql("UPDATE uploads SET committed_at = :at WHERE upload_id = :id AND committed_at IS NULL")
            .bind("at", at.toDb()).bind("id", id.value).fetch().awaitRowsUpdated() == 1L

    override suspend fun countOpen(owner: UserId, now: Instant): Int =
        db.sql("SELECT COUNT(*) AS open FROM uploads WHERE owner_id = :owner AND committed_at IS NULL AND expires_at > :now")
            .bind("owner", owner.value).bind("now", now.toDb())
            .map { row -> row.long("open").toInt() }.awaitOne()

    override suspend fun uncommittedExpiredBefore(cutoff: Instant, limit: Int): List<Upload> =
        db.sql("$SELECT WHERE committed_at IS NULL AND expires_at < :cutoff ORDER BY expires_at LIMIT :limit")
            .bind("cutoff", cutoff.toDb()).bind("limit", limit)
            .map(::toUpload).flow().toList()

    override suspend fun deleteUncommitted(id: UploadId): Boolean =
        db.sql("DELETE FROM uploads WHERE upload_id = :id AND committed_at IS NULL")
            .bind("id", id.value).fetch().awaitRowsUpdated() == 1L

    private companion object {
        const val SELECT = "SELECT upload_id, owner_id, size_bytes, created_at, expires_at, committed_at FROM uploads"

        fun toUpload(row: Readable) = Upload(
            id = UploadId(row.string("upload_id")),
            owner = UserId(row.string("owner_id")),
            sizeBytes = row.long("size_bytes"),
            createdAt = row.instant("created_at"),
            expiresAt = row.instant("expires_at"),
            committedAt = row.instantOrNull("committed_at"),
        )
    }
}
