package com.techullurgy.howzapp.feature.status.data

import com.techullurgy.howzapp.common.dto.MediaDto
import com.techullurgy.howzapp.common.dto.StatusContentDto
import com.techullurgy.howzapp.common.dto.StatusDto
import com.techullurgy.howzapp.common.dto.StatusViewerDto
import com.techullurgy.howzapp.common.requests.NewStatusRequest
import com.techullurgy.howzapp.common.requests.StatusFeedRequest
import com.techullurgy.howzapp.common.requests.StatusViewRequest
import com.techullurgy.howzapp.common.requests.StatusViewersRequest
import com.techullurgy.howzapp.common.responses.NewStatusResponse
import com.techullurgy.howzapp.common.responses.StatusFeedResponse
import com.techullurgy.howzapp.common.responses.StatusViewersResponse
import com.techullurgy.howzapp.core.network.http.HttpException
import com.techullurgy.howzapp.core.network.http.NetworkClient
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.TypeToken
import com.techullurgy.howzapp.feature.status.data.remote.RemoteStatusApi
import com.techullurgy.howzapp.feature.status.data.remote.StatusApiRoutes
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class RemoteStatusApiTest {

    /** Records every request and answers from [respond]; exceptions model HTTP/IO failures. */
    private class FakeNetworkClient(
        private val respond: (NetworkRequestParams) -> Any
    ) : NetworkClient {
        val requests = mutableListOf<NetworkRequestParams>()

        override suspend fun <T : Any> execute(params: NetworkRequestParams, typeToken: TypeToken<T>): T {
            requests += params
            @Suppress("UNCHECKED_CAST")
            return respond(params) as T
        }
    }

    private fun api(client: FakeNetworkClient) = RemoteStatusApi(SafeNetworkRequest(client))

    private val NetworkRequestParams.body: Any?
        get() = (this as? NetworkRequestParams.WithBody<*>)?.body

    private val text = StatusContentDto.TextStatusDto("Hi", 0xFF112233)

    private fun dto(id: String) = StatusDto(id, "u1", text, createdAt = 1_000, expiresAt = 1_000 + 86_400_000)

    @Test
    fun `when loading the feed then posts StatusFeedRequest and returns the statuses`() = runTest {
        val client = FakeNetworkClient { StatusFeedResponse(listOf(dto("s1"), dto("s2"))) }

        val result = api(client).getStatusFeed(sinceTimestamp = 500)

        assertEquals(listOf("s1", "s2"), result.getOrThrow().map { it.statusId })
        val request = client.requests.single()
        assertEquals(StatusApiRoutes.STATUS_FEED, request.url)
        assertEquals(NetworkRequestMethod.POST, request.method)
        assertEquals(StatusFeedRequest(500), request.body)
    }

    @Test
    fun `when creating a status then posts NewStatusRequest with the batch id and returns the stored status`() = runTest {
        val client = FakeNetworkClient { NewStatusResponse(dto("server_1")) }

        val created = api(client).createStatus("batch_1", text).getOrThrow()

        assertEquals("server_1", created.statusId)
        val request = client.requests.single()
        assertEquals(StatusApiRoutes.CREATE_STATUS, request.url)
        assertEquals(NewStatusRequest("batch_1", text), request.body)
    }

    @Test
    fun `when creating a status fails then it is not retried`() = runTest {
        val client = FakeNetworkClient { throw HttpException(status = 503, body = "busy") }

        val result = api(client).createStatus("batch_1", text)

        assertTrue(result.isFailure)
        assertIs<HttpException>(result.exceptionOrNull())
        assertEquals(1, client.requests.size)
    }

    @Test
    fun `when reporting a view then posts StatusViewRequest with epoch millis`() = runTest {
        val client = FakeNetworkClient { Unit }

        val result = api(client).sendViewReceipt(
            StatusViewReceipt("s1", "alice", Instant.fromEpochMilliseconds(7_000))
        )

        assertTrue(result.isSuccess)
        val request = client.requests.single()
        assertEquals(StatusApiRoutes.STATUS_VIEW, request.url)
        assertEquals(StatusViewRequest("s1", "alice", 7_000), request.body)
    }

    @Test
    fun `when loading viewers then posts StatusViewersRequest and returns them`() = runTest {
        val client = FakeNetworkClient {
            StatusViewersResponse("s1", listOf(StatusViewerDto("bob", 9_000)))
        }

        val viewers = api(client).getViewers("s1").getOrThrow()

        assertEquals(listOf(StatusViewerDto("bob", 9_000)), viewers)
        val request = client.requests.single()
        assertEquals(StatusApiRoutes.STATUS_VIEWERS, request.url)
        assertEquals(StatusViewersRequest("s1"), request.body)
    }

    @Test
    fun `when a read fails transiently then it is retried`() = runTest {
        var call = 0
        val client = FakeNetworkClient {
            call++
            if (call == 1) throw HttpException(status = 503, body = "busy")
            StatusFeedResponse(listOf(dto("s1")))
        }

        val result = api(client).getStatusFeed(0)

        assertEquals(listOf("s1"), result.getOrThrow().map { it.statusId })
        assertEquals(2, client.requests.size)
    }

    @Suppress("unused")
    private val unusedMedia = MediaDto("m", "u", null, "image/png", 1, null, null)
}
