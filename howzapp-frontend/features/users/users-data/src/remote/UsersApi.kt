package com.techullurgy.howzapp.feature.users.data.remote

import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UserQueryRequest
import com.techullurgy.howzapp.common.responses.ContactsResponse
import com.techullurgy.howzapp.common.responses.UserQueryResponse
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

internal interface UsersApi {
    suspend fun getMe(): Result<UserDto>
    suspend fun getContacts(): Result<List<UserDto>>
    suspend fun queryUsers(userIds: List<String>): Result<List<UserDto>>
}

/** [UsersApi] over the app's authenticated [SafeNetworkRequest]; all reads, so transient failures are retried. */
@Singleton(binds = [UsersApi::class])
internal class RemoteUsersApi(
    @Provided private val networkRequest: SafeNetworkRequest,
) : UsersApi {

    override suspend fun getMe(): Result<UserDto> = with(networkRequest) {
        safeNetworkFlow<UserDto>(
            params = NetworkRequestParams.WithoutBody(url = UsersApiRoutes.ME, method = NetworkRequestMethod.GET),
            config = READ_CONFIG
        ).first()
    }

    override suspend fun getContacts(): Result<List<UserDto>> = with(networkRequest) {
        safeNetworkFlow<ContactsResponse>(
            params = NetworkRequestParams.WithoutBody(url = UsersApiRoutes.CONTACTS, method = NetworkRequestMethod.GET),
            config = READ_CONFIG
        ).first()
    }.map { it.contacts }

    override suspend fun queryUsers(userIds: List<String>): Result<List<UserDto>> = with(networkRequest) {
        safeNetworkFlow<UserQueryResponse>(
            params = NetworkRequestParams.WithBody(
                url = UsersApiRoutes.USERS_QUERY,
                method = NetworkRequestMethod.POST,
                body = UserQueryRequest(userIds)
            ),
            config = READ_CONFIG
        ).first()
    }.map { it.users }

    private companion object {
        val READ_CONFIG = NetworkConfig(maxRetries = 2)
    }
}
