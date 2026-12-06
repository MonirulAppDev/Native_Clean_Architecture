// [Phase 2 - Step 3] Added OkHttp TokenAuthenticator to refresh expired tokens on 401, retry safely, and force logout on failure
package com.example.myapplication.core.network

import com.example.myapplication.core.common.SessionManager
import com.example.myapplication.core.storage.TokenManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenManager: TokenManager,
    private val tokenRefreshApi: TokenRefreshApi,
    private val sessionManager: SessionManager
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Stop retrying after MAX_RETRY_COUNT to prevent infinite 401 loops
        if (responseCount(response) >= MAX_RETRY_COUNT) {
            return null
        }

        val failedRequestToken = response.request
            .header(AuthInterceptor.HEADER_AUTHORIZATION)
            ?.removePrefix(AuthInterceptor.BEARER_PREFIX)

        return synchronized(this) {
            runBlocking {
                val currentAccessToken = tokenManager.getAccessToken()

                // If another concurrent thread already refreshed the token, retry immediately with the new token
                if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedRequestToken) {
                    return@runBlocking buildAuthenticatedRequest(response.request, currentAccessToken)
                }

                val refreshToken = tokenManager.getRefreshToken()
                if (refreshToken.isNullOrBlank()) {
                    forceLogout()
                    return@runBlocking null
                }

                val refreshResponse = runCatching {
                    tokenRefreshApi.refreshToken(RefreshTokenRequest(refreshToken))
                }.getOrNull()

                val newTokens = refreshResponse?.takeIf { it.isSuccessful }?.body()
                if (newTokens == null || newTokens.accessToken.isBlank()) {
                    forceLogout()
                    return@runBlocking null
                }

                tokenManager.saveTokens(
                    accessToken = newTokens.accessToken,
                    refreshToken = newTokens.refreshToken ?: refreshToken
                )

                buildAuthenticatedRequest(response.request, newTokens.accessToken)
            }
        }
    }

    private suspend fun forceLogout() {
        tokenManager.clearTokens()
        sessionManager.notifySessionExpired()
    }

    private fun buildAuthenticatedRequest(originalRequest: Request, accessToken: String): Request =
        originalRequest.newBuilder()
            .header(
                AuthInterceptor.HEADER_AUTHORIZATION,
                "${AuthInterceptor.BEARER_PREFIX}$accessToken"
            )
            .build()

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private companion object {
        const val MAX_RETRY_COUNT = 2
    }
}
