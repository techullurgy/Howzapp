package com.techullurgy.howzapp.feature.auth.data.remote

import com.techullurgy.howzapp.common.requests.LogoutRequest
import com.techullurgy.howzapp.common.requests.SignInCodeRequest
import com.techullurgy.howzapp.common.requests.VerifySignInCodeRequest
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.common.responses.SignInCodeResponse
import com.techullurgy.howzapp.core.network.http.NetworkConfig
import com.techullurgy.howzapp.core.network.http.NetworkRequestMethod
import com.techullurgy.howzapp.core.network.http.NetworkRequestParams
import com.techullurgy.howzapp.core.network.http.SafeNetworkRequest
import com.techullurgy.howzapp.core.network.http.safeNetworkFlow
import com.techullurgy.howzapp.core.qualifiers.PublicNetwork
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

internal interface AuthApi {
    suspend fun requestCode(phone: String): Result<SignInCodeResponse>
    suspend fun verifyCode(phone: String, code: String): Result<AuthResponse>
    suspend fun logout(refreshToken: String): Result<Unit>
}

/**
 * [AuthApi] over the **public** [SafeNetworkRequest] (no bearer token: the user is not signed in yet, and logout
 * identifies the session by its refresh token). Nothing is retried: each call is a user action with its own error.
 */
@Singleton(binds = [AuthApi::class])
internal class RemoteAuthApi(
    @Provided @PublicNetwork private val networkRequest: SafeNetworkRequest,
) : AuthApi {

    override suspend fun requestCode(phone: String): Result<SignInCodeResponse> =
        post(AuthApiRoutes.REQUEST_CODE, SignInCodeRequest(phone))

    override suspend fun verifyCode(phone: String, code: String): Result<AuthResponse> =
        post(AuthApiRoutes.VERIFY_CODE, VerifySignInCodeRequest(phone, code))

    override suspend fun logout(refreshToken: String): Result<Unit> =
        post(AuthApiRoutes.LOGOUT, LogoutRequest(refreshToken))

    private suspend inline fun <reified Body, reified Response : Any> post(url: String, body: Body): Result<Response> =
        with(networkRequest) {
            safeNetworkFlow<Response>(
                params = NetworkRequestParams.WithBody(url = url, method = NetworkRequestMethod.POST, body = body),
                config = NetworkConfig(maxRetries = 0)
            ).first()
        }
}
