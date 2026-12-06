// [Phase 2 - Step 3] Added unit tests for TokenAuthenticator covering 401 refresh & retry, logout on failure, concurrent refresh dedup, and retry cap
package com.example.myapplication.core.network

import app.cash.turbine.test
import com.example.myapplication.core.common.SessionEvent
import com.example.myapplication.core.common.SessionManager
import com.example.myapplication.core.storage.TokenManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Response as RetrofitResponse

class TokenAuthenticatorTest {

    private fun build401Response(
        authHeader: String? = "Bearer expired_access",
        priorResponse: Response? = null
    ): Response {
        val requestBuilder = Request.Builder().url("https://api.example.com/profile")
        if (authHeader != null) {
            requestBuilder.header(AuthInterceptor.HEADER_AUTHORIZATION, authHeader)
        }
        return Response.Builder()
            .request(requestBuilder.build())
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("Unauthorized")
            .body("{}".toResponseBody())
            .priorResponse(priorResponse)
            .build()
    }

    @Test
    fun `refreshes token on 401, saves new tokens, and retries request with fresh Bearer header`() {
        val tokenManager = mockk<TokenManager>(relaxed = true) {
            coEvery { getAccessToken() } returns "expired_access"
            coEvery { getRefreshToken() } returns "valid_refresh"
        }
        val refreshApi = mockk<TokenRefreshApi> {
            coEvery { refreshToken(RefreshTokenRequest("valid_refresh")) } returns
                RetrofitResponse.success(
                    RefreshTokenResponse(
                        accessToken = "fresh_access",
                        refreshToken = "fresh_refresh"
                    )
                )
        }
        val sessionManager = SessionManager()
        val authenticator = TokenAuthenticator(tokenManager, refreshApi, sessionManager)

        val retriedRequest = authenticator.authenticate(null, build401Response())

        assertNotNull(retriedRequest)
        assertEquals(
            "Bearer fresh_access",
            retriedRequest?.header(AuthInterceptor.HEADER_AUTHORIZATION)
        )
        coVerify { tokenManager.saveTokens("fresh_access", "fresh_refresh") }
        coVerify(exactly = 0) { tokenManager.clearTokens() }
    }

    @Test
    fun `clears tokens and emits SessionExpired when refresh API fails`() = runTest {
        val tokenManager = mockk<TokenManager>(relaxed = true) {
            coEvery { getAccessToken() } returns "expired_access"
            coEvery { getRefreshToken() } returns "revoked_refresh"
        }
        val refreshApi = mockk<TokenRefreshApi> {
            coEvery { refreshToken(RefreshTokenRequest("revoked_refresh")) } returns
                RetrofitResponse.error(401, "{}".toResponseBody())
        }
        val sessionManager = SessionManager()
        val authenticator = TokenAuthenticator(tokenManager, refreshApi, sessionManager)

        sessionManager.sessionEvents.test {
            val retriedRequest = authenticator.authenticate(null, build401Response())

            assertNull(retriedRequest)
            assertEquals(SessionEvent.SessionExpired, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { tokenManager.clearTokens() }
    }

    @Test
    fun `forces logout without calling refresh API when refresh token is missing`() = runTest {
        val tokenManager = mockk<TokenManager>(relaxed = true) {
            coEvery { getAccessToken() } returns "expired_access"
            coEvery { getRefreshToken() } returns null
        }
        val refreshApi = mockk<TokenRefreshApi>()
        val sessionManager = SessionManager()
        val authenticator = TokenAuthenticator(tokenManager, refreshApi, sessionManager)

        sessionManager.sessionEvents.test {
            val retriedRequest = authenticator.authenticate(null, build401Response())

            assertNull(retriedRequest)
            assertEquals(SessionEvent.SessionExpired, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify(exactly = 0) { refreshApi.refreshToken(any()) }
        coVerify { tokenManager.clearTokens() }
    }

    @Test
    fun `reuses already refreshed token without duplicate refresh API call`() {
        val tokenManager = mockk<TokenManager>(relaxed = true) {
            coEvery { getAccessToken() } returns "already_refreshed_access"
        }
        val refreshApi = mockk<TokenRefreshApi>()
        val sessionManager = SessionManager()
        val authenticator = TokenAuthenticator(tokenManager, refreshApi, sessionManager)

        val retriedRequest = authenticator.authenticate(
            null,
            build401Response(authHeader = "Bearer old_expired_access")
        )

        assertNotNull(retriedRequest)
        assertEquals(
            "Bearer already_refreshed_access",
            retriedRequest?.header(AuthInterceptor.HEADER_AUTHORIZATION)
        )
        coVerify(exactly = 0) { refreshApi.refreshToken(any()) }
    }

    @Test
    fun `returns null when max retry count is reached to avoid infinite 401 loops`() {
        val tokenManager = mockk<TokenManager>(relaxed = true)
        val refreshApi = mockk<TokenRefreshApi>()
        val sessionManager = SessionManager()
        val authenticator = TokenAuthenticator(tokenManager, refreshApi, sessionManager)

        val first401 = build401Response()
        val second401 = build401Response(priorResponse = first401)

        val retriedRequest = authenticator.authenticate(null, second401)

        assertNull(retriedRequest)
        coVerify(exactly = 0) { refreshApi.refreshToken(any()) }
    }
}
