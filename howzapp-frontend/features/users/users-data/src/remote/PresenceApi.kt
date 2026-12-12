@file:Suppress("unused")

package com.techullurgy.howzapp.feature.users.data.remote

import com.techullurgy.howzapp.common.dto.PresenceDto
import com.techullurgy.howzapp.common.requests.PresenceQueryRequest
import com.techullurgy.howzapp.common.responses.PresenceQueryResponse
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

internal interface PresenceApi {
    /** Presence of each user as this user may see it (privacy applied by the server). */
    suspend fun queryPresence(userIds: List<String>): Result<List<PresenceDto>>
}

internal object PresenceApiRoutes {
    /** POST PresenceQueryRequest → PresenceQueryResponse (user-service) */
    const val PRESENCE_QUERY = "/presence/query"
}

@Singleton(binds = [PresenceApi::class])
internal class RemotePresenceApi(
    @Provided private val networkRequest: SafeNetworkRequest,
) : PresenceApi {
    override suspend fun queryPresence(userIds: List<String>): Result<List<PresenceDto>> =
        with(networkRequest) {
            safeNetworkFlow<PresenceQueryResponse>(
                params = NetworkRequestParams.WithBody(
                    url = PresenceApiRoutes.PRESENCE_QUERY,
                    method = NetworkRequestMethod.POST,
                    body = PresenceQueryRequest(userIds)
                ),
                config = NetworkConfig(maxRetries = 2)
            ).first()
        }.map { it.presences }
}
