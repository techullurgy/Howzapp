package com.techullurgy.howzapp.base.network.http

import com.techullurgy.howzapp.common.requests.RefreshTokenRequest
import com.techullurgy.howzapp.common.responses.AuthResponse
import com.techullurgy.howzapp.core.session.AuthInfo
import com.techullurgy.howzapp.core.session.UserSessionPreferences
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.AuthConfig
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.coroutines.cancellation.CancellationException

interface AuthConfigurer {
    fun configure(config: AuthConfig)
}

internal object AuthRoutes {
    /** POST [RefreshTokenRequest] → [AuthResponse] (public: sent without a bearer token). */
    const val REFRESH = "/auth/refresh"
}

/**
 * Bearer tokens for the auth-enabled client (every feature API and the websocket handshake).
 *
 * - Tokens are **not cached** by Ktor: every request reads the stored session ([UserSessionPreferences], an in-memory
 *   DataStore read), so signing in as someone else or signing out takes effect at once with no cache to clear.
 * - On a 401 Ktor calls [refresh] once (concurrent 401s share it) and retries the request with the stored new pair.
 * - A refresh the server rejects (401/403) ends the session (`setAuthInfo(null)`, which also disconnects sync).
 *   Any other failure (offline, 5xx) keeps the session: the request just fails and a later one tries again.
 */
@Singleton
internal class KtorAuthConfigurer(
    @Provided private val sessionPreferences: UserSessionPreferences,
) : AuthConfigurer {

    override fun configure(config: AuthConfig) {
        config.bearer {
            cacheTokens = false
            loadTokens { currentSession()?.toBearerTokens() }
            refreshTokens { refresh() }
        }
    }

    private suspend fun RefreshTokensParams.refresh(): BearerTokens? {
        val session = currentSession() ?: return null

        // The failed request carried an older token: another refresh already stored a new pair, just retry with it.
        val sentToken = response.call.request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
        if (sentToken != null && sentToken != session.accessToken) return session.toBearerTokens()

        val refreshResponse = try {
            client.post(AuthRoutes.REFRESH) {
                markAsRefreshTokenRequest()
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(session.refreshToken))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }

        val latest = currentSession()
        // Signed out, or the session changed while refreshing: keep what is stored now.
        if (latest?.refreshToken != session.refreshToken) return latest?.toBearerTokens()

        return when {
            refreshResponse.status.isSuccess() -> {
                val tokens = try {
                    refreshResponse.body<AuthResponse>()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    return null
                }
                AuthInfo(id = tokens.userId, accessToken = tokens.accessToken, refreshToken = tokens.refreshToken)
                    .also { sessionPreferences.setAuthInfo(it) }
                    .toBearerTokens()
            }

            refreshResponse.status == HttpStatusCode.Unauthorized || refreshResponse.status == HttpStatusCode.Forbidden -> {
                sessionPreferences.setAuthInfo(null)
                null
            }

            else -> null
        }
    }

    private suspend fun currentSession(): AuthInfo? = sessionPreferences.observeAuthInfo().first()

    private fun AuthInfo.toBearerTokens() = BearerTokens(accessToken = accessToken, refreshToken = refreshToken)
}
