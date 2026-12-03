@file:Suppress("unused")

package com.techullurgy.howzapp.feature.status.data.remote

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
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import com.techullurgy.howzapp.feature.status.data.repos.StatusApi
import com.techullurgy.howzapp.feature.status.domain.api.models.StatusViewReceipt
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * [StatusApi] over the app's authenticated [SafeNetworkRequest].
 *
 * Reads retry transient failures. Writes (create, view receipt) do not: their callers already
 * retry, and the outbox processor must see a failure.
 */
@Singleton(binds = [StatusApi::class])
internal class RemoteStatusApi(
    @Provided private val networkRequest: SafeNetworkRequest,
) : StatusApi {

    override suspend fun getStatusFeed(sinceTimestamp: Long): Result<List<StatusDto>> =
        post<StatusFeedRequest, StatusFeedResponse>(
            url = StatusApiRoutes.STATUS_FEED,
            body = StatusFeedRequest(sinceTimestamp),
            config = READ_CONFIG
        ).map { it.statuses }

    override suspend fun createStatus(localBatchId: String, content: StatusContentDto): Result<StatusDto> =
        post<NewStatusRequest, NewStatusResponse>(
            url = StatusApiRoutes.CREATE_STATUS,
            body = NewStatusRequest(localBatchId, content),
            config = WRITE_CONFIG
        ).map { it.status }

    override suspend fun sendViewReceipt(receipt: StatusViewReceipt): Result<Unit> = post(
        url = StatusApiRoutes.STATUS_VIEW,
        body = StatusViewRequest(
            statusId = receipt.statusId,
            ownerId = receipt.ownerId,
            viewedAt = receipt.viewedAt.toEpochMilliseconds()
        ),
        config = WRITE_CONFIG
    )

    override suspend fun getViewers(statusId: String): Result<List<StatusViewerDto>> =
        post<StatusViewersRequest, StatusViewersResponse>(
            url = StatusApiRoutes.STATUS_VIEWERS,
            body = StatusViewersRequest(statusId),
            config = READ_CONFIG
        ).map { it.viewers }

    private suspend inline fun <reified Body, reified Response : Any> post(
        url: String,
        body: Body,
        config: NetworkConfig
    ): Result<Response> = with(networkRequest) {
        safeNetworkFlow<Response>(
            params = NetworkRequestParams.WithBody(
                url = url,
                method = NetworkRequestMethod.POST,
                body = body
            ),
            config = config
        ).first()
    }

    private companion object {
        val READ_CONFIG = NetworkConfig(maxRetries = 2)
        val WRITE_CONFIG = NetworkConfig(maxRetries = 0)
    }
}
