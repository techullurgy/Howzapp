package com.techullurgy.howzapp.feature.chats.data

import com.techullurgy.howzapp.feature.chats.data.repos.ConversationLocalRepository
import com.techullurgy.howzapp.feature.chats.data.repos.ConversationRepositoryImpl
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUpload
import com.techullurgy.howzapp.feature.chats.domain.api.models.MessageUploadStatus
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConversationRepositoryUploadsTest {

    private fun upload(id: String, status: MessageUploadStatus?) =
        MessageUpload(batchId = "batch_1", uploadId = id, identifier = "file://$id", status = status)

    private fun repo(uploads: List<MessageUpload>) = ConversationRepositoryImpl(
        conversationLocalRepository = mock<ConversationLocalRepository> {
            everySuspend { findUploads("batch_1") } returns uploads
            everySuspend { findUpload("batch_1", "missing") } returns null
        },
        conversationApi = mock(),
        database = mock(),
        resolveUsersUseCase = NoUserLookup()
    )

    @Test
    fun `when finding pending uploads then returns every upload that has not completed`() = runTest {
        val repo = repo(
            listOf(
                upload("never_started", null),
                upload("interrupted", MessageUploadStatus.Uploading(40f)),
                upload("failed", MessageUploadStatus.Failed),
                upload("cancelled", MessageUploadStatus.Cancelled),
                upload("done", MessageUploadStatus.Completed("https://cdn/done")),
            )
        )

        assertEquals(
            listOf("never_started", "interrupted", "failed", "cancelled"),
            repo.findBatchInMessageUploadsPending("batch_1").map { it.uploadId }
        )
    }

    @Test
    fun `when checking a batch then it is complete only if every upload completed`() = runTest {
        assertTrue(
            repo(listOf(upload("a", MessageUploadStatus.Completed("u1")), upload("b", MessageUploadStatus.Completed("u2"))))
                .isBatchUploadCompleteSuccessfully("batch_1")
        )
        assertFalse(
            repo(listOf(upload("a", MessageUploadStatus.Completed("u1")), upload("b", MessageUploadStatus.Failed)))
                .isBatchUploadCompleteSuccessfully("batch_1")
        )
    }

    @Test
    fun `when an upload entry does not exist then lookup fails loudly`() = runTest {
        assertFailsWith<IllegalStateException> {
            repo(emptyList()).findMessageUploadEntry("batch_1", "missing")
        }
    }
}
