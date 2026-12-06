// [Phase 2 - Step 2] Added OkHttp AuthInterceptor to automatically attach Authorization: Bearer <token> headers
package com.example.myapplication.core.network

import com.example.myapplication.core.storage.TokenManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Skip auth and strip the internal marker header for public endpoints (e.g., login, register)
        if (originalRequest.header(HEADER_NO_AUTH) != null) {
            val cleanedRequest = originalRequest.newBuilder()
                .removeHeader(HEADER_NO_AUTH)
                .build()
            return chain.proceed(cleanedRequest)
        }

        // Preserve any Authorization header explicitly set on the request
        if (originalRequest.header(HEADER_AUTHORIZATION) != null) {
            return chain.proceed(originalRequest)
        }

        val accessToken = runBlocking { tokenManager.getAccessToken() }
        if (accessToken.isNullOrBlank()) {
            return chain.proceed(originalRequest)
        }

        val authenticatedRequest = originalRequest.newBuilder()
            .header(HEADER_AUTHORIZATION, "$BEARER_PREFIX$accessToken")
            .build()

        return chain.proceed(authenticatedRequest)
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        const val HEADER_NO_AUTH = "No-Authentication"
        const val NO_AUTH_HEADER = "$HEADER_NO_AUTH: true"
    }
}
