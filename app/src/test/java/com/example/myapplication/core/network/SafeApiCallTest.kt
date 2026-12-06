// [Phase 2 - Step 4] Added unit tests for Resource and safeApiCall covering Success, No Internet, Timeout, 4xx/5xx, Serialization, Cancellation, and Flow loading
package com.example.myapplication.core.network

import app.cash.turbine.test
import com.example.myapplication.core.common.AppError
import com.example.myapplication.core.common.Resource
import com.example.myapplication.core.common.map
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class SafeApiCallTest {

    @Test
    fun `returns Success when API responds 200 with non-null body`() = runTest {
        val result = safeApiCall { Response.success("hello") }

        assertEquals(Resource.Success("hello"), result)
    }

    @Test
    fun `maps UnknownHostException to AppError Network`() = runTest {
        val result = safeApiCall<String> { throw UnknownHostException("Unable to resolve host") }

        assertTrue(result is Resource.Error)
        assertTrue((result as Resource.Error).error is AppError.Network)
    }

    @Test
    fun `maps SocketTimeoutException to AppError Timeout`() = runTest {
        val result = safeApiCall<String> { throw SocketTimeoutException("timeout") }

        assertTrue(result is Resource.Error)
        assertTrue((result as Resource.Error).error is AppError.Timeout)
    }

    @Test
    fun `maps HTTP 400 with JSON message to AppError Client`() = runTest {
        val errorBody = """{"message":"Invalid email address"}""".toResponseBody()
        val result = safeApiCall<String> { Response.error(400, errorBody) }

        assertTrue(result is Resource.Error)
        val error = (result as Resource.Error).error
        assertTrue(error is AppError.Client)
        assertEquals(400, (error as AppError.Client).code)
        assertEquals("Invalid email address", error.message)
    }

    @Test
    fun `maps HTTP 500 to AppError Server`() = runTest {
        val result = safeApiCall<String> { Response.error(500, "".toResponseBody()) }

        assertTrue(result is Resource.Error)
        val error = (result as Resource.Error).error
        assertTrue(error is AppError.Server)
        assertEquals(500, (error as AppError.Server).code)
    }

    @Test
    fun `maps SerializationException to AppError Serialization`() = runTest {
        val result = safeApiCall<String> { throw SerializationException("Unexpected JSON token") }

        assertTrue(result is Resource.Error)
        assertTrue((result as Resource.Error).error is AppError.Serialization)
    }

    @Test(expected = CancellationException::class)
    fun `rethrows CancellationException instead of swallowing it`() = runTest {
        safeApiCall<String> { throw CancellationException("Job cancelled") }
    }

    @Test
    fun `safeApiFlow emits Loading then Success`() = runTest {
        safeApiFlow { Response.success(42) }.test {
            assertEquals(Resource.Loading, awaitItem())
            assertEquals(Resource.Success(42), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `Resource map transforms Success data and keeps Error unchanged`() {
        val success: Resource<Int> = Resource.Success(5)
        val mappedSuccess = success.map { it * 2 }
        assertEquals(Resource.Success(10), mappedSuccess)

        val failure: Resource<Int> = Resource.Error(AppError.Network())
        val mappedFailure = failure.map { it * 2 }
        assertEquals(failure, mappedFailure)
    }
}
