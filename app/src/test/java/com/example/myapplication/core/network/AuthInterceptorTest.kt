// [Phase 2 - Step 2] Added unit tests for AuthInterceptor covering Bearer injection, null/blank tokens, custom headers, and No-Authentication
package com.example.myapplication.core.network

import com.example.myapplication.core.storage.TokenManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInterceptorTest {

    private fun createChain(
        request: Request,
        capturedRequest: io.mockk.CapturingSlot<Request>
    ): Interceptor.Chain = mockk {
        every { request() } returns request
        every { proceed(capture(capturedRequest)) } answers {
            Response.Builder()
                .request(capturedRequest.captured)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("{}".toResponseBody())
                .build()
        }
    }

    @Test
    fun `attaches Bearer Authorization header when access token is present`() {
        val tokenManager = mockk<TokenManager> {
            coEvery { getAccessToken() } returns "secret_jwt_token"
        }
        val interceptor = AuthInterceptor(tokenManager)
        val request = Request.Builder().url("https://api.example.com/profile").build()
        val captured = slot<Request>()

        interceptor.intercept(createChain(request, captured))

        assertEquals(
            "Bearer secret_jwt_token",
            captured.captured.header(AuthInterceptor.HEADER_AUTHORIZATION)
        )
    }

    @Test
    fun `does not attach Authorization header when access token is null or blank`() {
        val tokenManager = mockk<TokenManager> {
            coEvery { getAccessToken() } returns null
        }
        val interceptor = AuthInterceptor(tokenManager)
        val request = Request.Builder().url("https://api.example.com/profile").build()
        val captured = slot<Request>()

        interceptor.intercept(createChain(request, captured))

        assertNull(captured.captured.header(AuthInterceptor.HEADER_AUTHORIZATION))
    }

    @Test
    fun `preserves existing Authorization header if already set on request`() {
        val tokenManager = mockk<TokenManager>()
        val interceptor = AuthInterceptor(tokenManager)
        val request = Request.Builder()
            .url("https://api.example.com/custom")
            .header(AuthInterceptor.HEADER_AUTHORIZATION, "Basic custom_creds")
            .build()
        val captured = slot<Request>()

        interceptor.intercept(createChain(request, captured))

        assertEquals(
            "Basic custom_creds",
            captured.captured.header(AuthInterceptor.HEADER_AUTHORIZATION)
        )
        coVerify(exactly = 0) { tokenManager.getAccessToken() }
    }

    @Test
    fun `skips auth and removes No-Authentication marker header for public endpoints`() {
        val tokenManager = mockk<TokenManager>()
        val interceptor = AuthInterceptor(tokenManager)
        val request = Request.Builder()
            .url("https://api.example.com/login")
            .header(AuthInterceptor.HEADER_NO_AUTH, "true")
            .build()
        val captured = slot<Request>()

        interceptor.intercept(createChain(request, captured))

        assertNull(captured.captured.header(AuthInterceptor.HEADER_AUTHORIZATION))
        assertNull(captured.captured.header(AuthInterceptor.HEADER_NO_AUTH))
        coVerify(exactly = 0) { tokenManager.getAccessToken() }
    }
}
