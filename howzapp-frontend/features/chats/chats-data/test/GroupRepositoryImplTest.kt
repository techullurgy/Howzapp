package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.feature.chats.data.remote.GroupIconUploader
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationApi
import com.techullurgy.howzapp.feature.chats.data.repos.GroupRepositoryImpl
import com.techullurgy.howzapp.feature.chats.domain.api.models.Conversation
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupError
import com.techullurgy.howzapp.feature.chats.domain.api.models.GroupException
import com.techullurgy.howzapp.feature.users.domain.api.models.UserId
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GroupRepositoryImplTest {

    private val group = Conversation.Group("g1", "Trip", "https://cdn/i.jpg", Instant.fromEpochMilliseconds(0), emptyList())

    private class FakeUploader(private val fail: Boolean = false) : GroupIconUploader {
        val uploaded = mutableListOf<String>()
        override suspend fun upload(fileIdentifier: String): String {
            if (fail) throw IOException("offline")
            uploaded += fileIdentifier
            return "https://cdn/i.jpg"
        }
    }

    private fun error(result: Result<*>) = (result.exceptionOrNull() as GroupException).error

    @Test
    fun `the photo is uploaded first and its url goes with the new group`() = runTest {
        val api = mock<ConversationApi> {
            everySuspend { createGroup("Trip", listOf("bob"), "https://cdn/i.jpg") } returns Result.success(group)
        }
        val uploader = FakeUploader()

        val result = GroupRepositoryImpl(api, uploader).createGroup("Trip", listOf(UserId("bob")), "file://i")

        assertEquals(group, result.getOrThrow())
        assertEquals(listOf("file://i"), uploader.uploaded)
    }

    @Test
    fun `a failed upload sends nothing`() = runTest {
        val api = mock<ConversationApi>()
        val repo = GroupRepositoryImpl(api, FakeUploader(fail = true))

        assertEquals(GroupError.UploadFailed, error(repo.createGroup("Trip", listOf(UserId("bob")), "file://i")))
        assertEquals(GroupError.UploadFailed, error(repo.changeGroupIcon("g1", "file://i")))
        verifySuspend(VerifyMode.not) { api.createGroup(any(), any(), any()) }
        verifySuspend(VerifyMode.not) { api.updateGroup(any(), any(), any()) }
    }

    @Test
    fun `server answers become what the user is told`() = runTest {
        val api = mock<ConversationApi> {
            everySuspend { addParticipant("g1", "a") } returns Result.failure(HttpException(403))
            everySuspend { addParticipant("g1", "b") } returns Result.failure(HttpException(404))
            everySuspend { addParticipant("g1", "c") } returns Result.failure(HttpException(422, """{"code":"chat.group_full"}"""))
            everySuspend { addParticipant("g1", "d") } returns Result.failure(HttpException(422, """{"code":"chat.other"}"""))
            everySuspend { addParticipant("g1", "e") } returns Result.failure(HttpException(503))
            everySuspend { addParticipant("g1", "f") } returns Result.failure(IOException("offline"))
        }
        val repo = GroupRepositoryImpl(api, FakeUploader())

        assertEquals(
            listOf(GroupError.NotAllowed, GroupError.NotAllowed, GroupError.GroupFull, GroupError.Rejected, GroupError.Unknown, GroupError.NoConnection),
            listOf("a", "b", "c", "d", "e", "f").map { error(repo.addMember("g1", UserId(it))) }
        )
    }
}
