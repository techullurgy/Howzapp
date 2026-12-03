package com.techullurgy.howzapp.feature.profile.data.remote

import com.techullurgy.howzapp.common.dto.PrivacySettingsDto
import com.techullurgy.howzapp.common.dto.UserDto
import com.techullurgy.howzapp.common.requests.UpdatePrivacyRequest
import com.techullurgy.howzapp.common.requests.UpdateProfileRequest
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

internal interface ProfileApi {
    suspend fun updateProfile(request: UpdateProfileRequest): Result<UserDto>
    suspend fun getPrivacy(): Result<PrivacySettingsDto>
    suspend fun putPrivacy(settings: PrivacySettingsDto): Result<PrivacySettingsDto>
}

/** [ProfileApi] over the authenticated [SafeNetworkRequest]. Writes are idempotent (PATCH/PUT), so they retry too. */
@Singleton(binds = [ProfileApi::class])
internal class RemoteProfileApi(
    @Provided private val networkRequest: SafeNetworkRequest,
) : ProfileApi {

    override suspend fun updateProfile(request: UpdateProfileRequest): Result<UserDto> = with(networkRequest) {
        safeNetworkFlow<UserDto>(
            params = NetworkRequestParams.WithBody(
                url = ProfileApiRoutes.ME_PROFILE,
                method = NetworkRequestMethod.PATCH,
                body = request
            ),
            config = CONFIG
        ).first()
    }

    override suspend fun getPrivacy(): Result<PrivacySettingsDto> = with(networkRequest) {
        safeNetworkFlow<PrivacySettingsDto>(
            params = NetworkRequestParams.WithoutBody(url = ProfileApiRoutes.ME_PRIVACY, method = NetworkRequestMethod.GET),
            config = CONFIG
        ).first()
    }

    override suspend fun putPrivacy(settings: PrivacySettingsDto): Result<PrivacySettingsDto> = with(networkRequest) {
        safeNetworkFlow<PrivacySettingsDto>(
            params = NetworkRequestParams.WithBody(
                url = ProfileApiRoutes.ME_PRIVACY,
                method = NetworkRequestMethod.PUT,
                body = UpdatePrivacyRequest(settings)
            ),
            config = CONFIG
        ).first()
    }

    private companion object {
        val CONFIG = NetworkConfig(maxRetries = 2)
    }
}
