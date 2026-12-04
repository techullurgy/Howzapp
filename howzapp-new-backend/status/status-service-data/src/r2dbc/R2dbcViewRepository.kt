package com.techullurgy.howzapp.server.status.data.r2dbc

import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.r2dbc.instant
import com.techullurgy.howzapp.server.platform.r2dbc.string
import com.techullurgy.howzapp.server.platform.r2dbc.toDb
import com.techullurgy.howzapp.server.status.domain.model.StatusId
import com.techullurgy.howzapp.server.status.domain.model.StatusView
import com.techullurgy.howzapp.server.status.domain.port.ViewRepository
import kotlinx.coroutines.flow.toList
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated
import org.springframework.r2dbc.core.flow
import org.springframework.stereotype.Repository

@Repository
class R2dbcViewRepository(private val db: DatabaseClient) : ViewRepository {

    override suspend fun addIfAbsent(view: StatusView): Boolean =
        db.sql(
            """
            INSERT INTO status_views (status_id, viewer_id, viewed_at)
            SELECT :statusId, :viewer, :at WHERE EXISTS (SELECT 1 FROM statuses WHERE status_id = :statusId)
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        )
            .bind("statusId", view.statusId.value).bind("viewer", view.viewer.value).bind("at", view.viewedAt.toDb())
            .fetch().awaitRowsUpdated() == 1L

    override suspend fun viewersOf(id: StatusId): List<StatusView> =
        db.sql("SELECT viewer_id, viewed_at FROM status_views WHERE status_id = :id ORDER BY viewed_at, viewer_id")
            .bind("id", id.value)
            .map { row -> StatusView(id, UserId(row.string("viewer_id")), row.instant("viewed_at")) }
            .flow().toList()
}
