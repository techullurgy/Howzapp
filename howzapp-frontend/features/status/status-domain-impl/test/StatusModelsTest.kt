package com.techullurgy.howzapp.feature.status.domain.impl

import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.UserStatuses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class StatusModelsTest {

    private val t0 = Instant.fromEpochMilliseconds(1_000_000)

    // --- Display duration per kind ---

    @Test
    fun `when the status is an image then it is shown for 10 seconds`() {
        assertEquals(10.seconds, StatusContent.Image(media(), caption = null).displayDuration)
    }

    @Test
    fun `when the status is a video then it is shown for its length up to 30 seconds`() {
        assertEquals(12.seconds, StatusContent.Video(media(), durationSeconds = 12, caption = null).displayDuration)
        assertEquals(30.seconds, StatusContent.Video(media(), durationSeconds = 30, caption = null).displayDuration)
        assertEquals(30.seconds, StatusContent.Video(media(), durationSeconds = 95, caption = null).displayDuration)
        assertEquals(1.seconds, StatusContent.Video(media(), durationSeconds = 0, caption = null).displayDuration)
    }

    @Test
    fun `when the status is audio then it is shown for its length up to 30 seconds`() {
        assertEquals(9.seconds, StatusContent.Audio(media(), durationSeconds = 9).displayDuration)
        assertEquals(30.seconds, StatusContent.Audio(media(), durationSeconds = 45).displayDuration)
        assertEquals(1.seconds, StatusContent.Audio(media(), durationSeconds = 0).displayDuration)
    }

    @Test
    fun `when the status is text then the time grows with its length within bounds`() {
        fun text(length: Int) = StatusContent.Text("x".repeat(length), 0xFF000000).displayDuration

        assertEquals(5.seconds, text(1))          // short text still gets the minimum
        assertEquals(10.seconds, text(100))       // 2s + 100 * 80ms
        assertTrue(text(200) > text(100))
        assertEquals(30.seconds, text(700))       // capped
    }

    // --- Expiry ---

    @Test
    fun `when 24 hours passed then the status is no longer active`() {
        val item = statusItem("s1", createdAt = t0)

        assertTrue(item.isActiveAt(t0 + 24.hours - 1.seconds))
        assertFalse(item.isActiveAt(t0 + 24.hours))
    }

    // --- Where watching starts ---

    @Test
    fun `when some statuses are new then watching starts at the first unseen one`() {
        val statuses = UserStatuses(
            "u1",
            listOf(
                statusItem("a", createdAt = t0, seen = true),
                statusItem("b", createdAt = t0 + 1.hours, seen = false),
                statusItem("c", createdAt = t0 + 2.hours, seen = false),
            )
        )

        assertEquals(1, statuses.startIndex)
        assertTrue(statuses.hasUnseen)
    }

    @Test
    fun `when everything was seen then watching starts from the beginning`() {
        val statuses = UserStatuses(
            "u1",
            listOf(
                statusItem("a", createdAt = t0, seen = true),
                statusItem("b", createdAt = t0 + 1.hours, seen = true),
            )
        )

        assertEquals(0, statuses.startIndex)
        assertFalse(statuses.hasUnseen)
    }

    @Test
    fun `when a user has statuses then the latest time is the newest status`() {
        val statuses = UserStatuses(
            "u1",
            listOf(statusItem("a", createdAt = t0), statusItem("b", createdAt = t0 + 3.hours))
        )

        assertEquals(t0 + 3.hours, statuses.latestAt)
    }

    @Test
    fun `when a user has no statuses then they cannot be part of the feed`() {
        assertFailsWith<IllegalArgumentException> { UserStatuses("u1", emptyList()) }
    }
}
