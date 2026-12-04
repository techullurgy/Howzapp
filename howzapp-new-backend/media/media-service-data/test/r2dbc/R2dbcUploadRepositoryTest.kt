package com.techullurgy.howzapp.server.media.data.r2dbc

import com.techullurgy.howzapp.server.media.domain.model.Upload
import com.techullurgy.howzapp.server.media.domain.model.UploadId
import com.techullurgy.howzapp.server.platform.domain.UserId
import com.techullurgy.howzapp.server.platform.testing.r2dbc.TestDatabase
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class R2dbcUploadRepositoryTest {
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val ann = UserId("ann")
    private val bob = UserId("bob")

    private fun id(n: Int) = UploadId("%032x".format(n))

    private fun upload(n: Int, owner: UserId = ann, expiresIn: Duration = Duration.ofMinutes(15)) =
        Upload(id(n), owner, sizeBytes = 5_000_000_000L + n, createdAt = now, expiresAt = now + expiresIn)

    private fun withRepository(block: suspend (R2dbcUploadRepository) -> Unit) = runTest {
        block(R2dbcUploadRepository(TestDatabase.create("db/migration/V1__media_schema.sql")))
    }

    @Test
    fun `uploads are stored, committed once and counted while open`() = withRepository { uploads ->
        uploads.insert(upload(1))
        uploads.insert(upload(2))
        uploads.insert(upload(3, owner = bob))
        uploads.insert(upload(4, expiresIn = Duration.ofMinutes(-1)))

        assertEquals(upload(1), uploads.findById(id(1)))
        assertNull(uploads.findById(id(9)))
        assertEquals(2, uploads.countOpen(ann, now))

        assertTrue(uploads.markCommitted(id(1), now.plusSeconds(5)))
        assertFalse(uploads.markCommitted(id(1), now.plusSeconds(6)))
        assertEquals(now.plusSeconds(5), uploads.findById(id(1))?.committedAt)
        assertEquals(1, uploads.countOpen(ann, now))
    }

    @Test
    fun `the clean-up sees only uncommitted expired uploads and loses to a commit`() = withRepository { uploads ->
        uploads.insert(upload(1, expiresIn = Duration.ofMinutes(-30)))
        uploads.insert(upload(2, expiresIn = Duration.ofMinutes(-60)))
        uploads.insert(upload(3, expiresIn = Duration.ofMinutes(-90)))
        uploads.insert(upload(4, expiresIn = Duration.ofMinutes(10)))
        uploads.markCommitted(id(3), now)

        val stale = uploads.uncommittedExpiredBefore(now, limit = 10)
        assertEquals(listOf(id(2), id(1)), stale.map { it.id })
        assertEquals(listOf(id(2)), uploads.uncommittedExpiredBefore(now, limit = 1).map { it.id })

        assertTrue(uploads.deleteUncommitted(id(2)))
        assertFalse(uploads.deleteUncommitted(id(2)))
        assertFalse(uploads.deleteUncommitted(id(3)), "committed uploads stay")
        assertNull(uploads.findById(id(2)))
        assertEquals(id(3), uploads.findById(id(3))?.id)
    }
}
