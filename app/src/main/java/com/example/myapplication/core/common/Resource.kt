// [Phase 2 - Step 4] Added sealed Resource<out T> and typed AppError hierarchy for centralized UI/domain error handling
package com.example.myapplication.core.common

sealed interface AppError {
    val message: String

    data class Network(
        override val message: String = "No internet connection. Please check your network and try again."
    ) : AppError

    data class Timeout(
        override val message: String = "The request timed out. Please try again."
    ) : AppError

    data class Client(
        val code: Int,
        override val message: String
    ) : AppError

    data class Server(
        val code: Int,
        override val message: String = "Server is currently unavailable. Please try again later."
    ) : AppError

    data class Serialization(
        override val message: String = "Failed to parse server response."
    ) : AppError

    data class Unknown(
        override val message: String = "Something went wrong. Please try again.",
        val cause: Throwable? = null
    ) : AppError
}

sealed interface Resource<out T> {
    data object Loading : Resource<Nothing>
    data class Success<out T>(val data: T) : Resource<T>
    data class Error(val error: AppError) : Resource<Nothing> {
        val message: String get() = error.message
    }
}

inline fun <T, R> Resource<T>.map(transform: (T) -> R): Resource<R> = when (this) {
    is Resource.Loading -> Resource.Loading
    is Resource.Success -> Resource.Success(transform(data))
    is Resource.Error -> this
}

inline fun <T> Resource<T>.onSuccess(action: (T) -> Unit): Resource<T> {
    if (this is Resource.Success) action(data)
    return this
}

inline fun <T> Resource<T>.onError(action: (AppError) -> Unit): Resource<T> {
    if (this is Resource.Error) action(error)
    return this
}

inline fun <T> Resource<T>.onLoading(action: () -> Unit): Resource<T> {
    if (this is Resource.Loading) action()
    return this
}
