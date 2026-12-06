// [Phase 2 - Step 4] Added centralized safeApiCall and safeApiFlow wrappers to map all network and HTTP errors in one place
package com.example.myapplication.core.network

import com.example.myapplication.core.common.AppError
import com.example.myapplication.core.common.Resource
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import retrofit2.Response

@Serializable
private data class ApiErrorBody(
    val message: String? = null,
    val error: String? = null
)

private val errorJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

suspend fun <T> safeApiCall(
    apiCall: suspend () -> Response<T>
): Resource<T> = try {
    val response = apiCall()
    if (response.isSuccessful) {
        val body = response.body()
        if (body != null) {
            Resource.Success(body)
        } else {
            Resource.Error(AppError.Unknown(message = "Empty response body from server."))
        }
    } else {
        Resource.Error(mapHttpError(response.code(), response.errorBody()?.string()))
    }
} catch (cancellation: CancellationException) {
    // Never swallow coroutine cancellation
    throw cancellation
} catch (_: SocketTimeoutException) {
    Resource.Error(AppError.Timeout())
} catch (_: UnknownHostException) {
    Resource.Error(AppError.Network())
} catch (_: ConnectException) {
    Resource.Error(AppError.Network())
} catch (_: IOException) {
    Resource.Error(AppError.Network())
} catch (_: SerializationException) {
    Resource.Error(AppError.Serialization())
} catch (httpException: HttpException) {
    val errorBody = runCatching { httpException.response()?.errorBody()?.string() }.getOrNull()
    Resource.Error(mapHttpError(httpException.code(), errorBody))
} catch (throwable: Throwable) {
    Resource.Error(
        AppError.Unknown(
            message = throwable.localizedMessage ?: "Something went wrong. Please try again.",
            cause = throwable
        )
    )
}

fun <T> safeApiFlow(
    apiCall: suspend () -> Response<T>
): Flow<Resource<T>> = flow {
    emit(Resource.Loading)
    emit(safeApiCall(apiCall))
}

private fun mapHttpError(code: Int, rawErrorBody: String?): AppError {
    val parsedMessage = parseServerMessage(rawErrorBody)
    return when (code) {
        in 400..499 -> AppError.Client(
            code = code,
            message = parsedMessage ?: defaultClientErrorMessage(code)
        )
        in 500..599 -> AppError.Server(
            code = code,
            message = parsedMessage ?: "Server error ($code). Please try again later."
        )
        else -> AppError.Unknown(
            message = parsedMessage ?: "Unexpected HTTP error ($code)."
        )
    }
}

private fun parseServerMessage(rawErrorBody: String?): String? {
    if (rawErrorBody.isNullOrBlank()) return null
    return runCatching {
        val parsed = errorJson.decodeFromString<ApiErrorBody>(rawErrorBody)
        parsed.message?.takeIf { it.isNotBlank() } ?: parsed.error?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

private fun defaultClientErrorMessage(code: Int): String = when (code) {
    400 -> "Invalid request. Please check your input."
    401 -> "Session expired. Please log in again."
    403 -> "You don't have permission to perform this action."
    404 -> "Requested resource was not found."
    422 -> "Validation failed. Please review the entered details."
    429 -> "Too many requests. Please wait a moment and try again."
    else -> "Request failed with error code $code."
}
