package com.techullurgy.howzapp.feature.status.data

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.websocket.StatusServerEvents
import com.techullurgy.howzapp.feature.status.data.mappers.toDomain
import com.techullurgy.howzapp.feature.status.data.mappers.toDto
import com.techullurgy.howzapp.feature.status.data.mappers.toEntity
import com.techullurgy.howzapp.feature.status.data.mappers.toStatusItem
import com.techullurgy.howzapp.feature.status.data.sync.toStatusEventIncoming
import com.techullurgy.howzapp.feature.status.db.converters.StatusColumnTypeConverters
import com.techullurgy.howzapp.feature.status.domain.api.events.StatusEvent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusContent
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusItem
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusMedia
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxEntry
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusOutboxStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatusMappersTest {

    private val media = StatusMedia("https://cdn/a.jpg", "https://cdn/a_t.jpg", "image/jpeg", 1_024, 640, 480)

    private val contents = listOf(
        StatusContent.Text("Hello", 0xFF112233),
        StatusContent.Image(media, caption = "Sunset"),
        StatusContent.Video(media.copy(mimeType = "video/mp4"), durationSeconds = 20, caption = null),
        StatusContent.Audio(media.copy(mimeType = "audio/mp4", width = null, height = null), durationSeconds = 14),
    )

    @Test
    fun `when content is stored in the database then it comes back unchanged`() {
        contents.forEach { content ->
            val entity = StatusItem("s1", "u1", content, Instant.fromEpochMilliseconds(1), Instant.fromEpochMilliseconds(2), false)
                .toEntity()

            val json = StatusColumnTypeConverters.statusContentStoredToString(entity.content)!!
            val restored = StatusColumnTypeConverters.stringToStatusContentStored(json)!!

            assertEquals(content, restored.toDomain())
        }
    }

    @Test
    fun `when a status entity is read then it maps to the domain status`() {
        val item = StatusItem("s1", "u1", contents[1], Instant.fromEpochMilliseconds(1_000), Instant.fromEpochMilliseconds(9_000), true)

        assertEquals(item, item.toEntity().toStatusItem())
    }

    @Test
    fun `when a status arrives from the server then epoch millis become instants and it starts unseen`() {
        val dto = StatusDto("s1", "u1", StatusContentDto.TextStatusDto("Hi", 1), createdAt = 1_000, expiresAt = 86_401_000)

        val item = dto.toStatusItem()

        assertEquals(Instant.fromEpochMilliseconds(1_000), item.createdAt)
        assertEquals(Instant.fromEpochMilliseconds(86_401_000), item.expiresAt)
        assertFalse(item.seenByMe)
        assertTrue(dto.toStatusItem(seenByMe = true).seenByMe)
    }

    @Test
    fun `when content goes to the server then media carries the given id`() {
        val dto = contents[1].toDto(mediaId = "o1") as StatusContentDto.ImageStatusDto

        assertEquals(MediaDto("o1", media.url, media.thumbnailUrl, media.mimeType, media.sizeBytes, 640, 480), dto.media)
        assertEquals("Sunset", dto.caption)
        assertEquals(contents[1], dto.toDomain())
    }

    @Test
    fun `when an audio status goes to the server and back then it is unchanged`() {
        val audio = contents.single { it is StatusContent.Audio }
        val dto = audio.toDto(mediaId = "o2") as StatusContentDto.AudioStatusDto

        assertEquals("o2", dto.media.id)
        assertEquals(14, dto.durationSeconds)
        assertEquals(audio, dto.toDomain())
    }

    @Test
    fun `when an outbox entry is stored then it comes back unchanged`() {
        val entry = StatusOutboxEntry(
            id = "o1",
            content = contents[2],
            localMediaIdentifier = "content://v",
            status = StatusOutboxStatus.FAILED,
            uploadProgress = 0.4f,
            createdAt = Instant.fromEpochMilliseconds(5),
            updateTime = Instant.fromEpochMilliseconds(6)
        )

        assertEquals(entry, entry.toEntity().toDomain())
    }

    @Test
    fun `when the server pushes events then they map to status events with instants`() {
        assertEquals(StatusEvent.Incoming.SyncTriggerEvent, StatusServerEvents.SyncTrigger.toStatusEventIncoming())

        val viewed = StatusServerEvents.StatusViewed("s1", "bob", 3_000).toStatusEventIncoming()
        assertEquals(StatusEvent.Incoming.StatusViewedEvent("s1", "bob", Instant.fromEpochMilliseconds(3_000)), viewed)
        assertNotNull(viewed)
    }
}
