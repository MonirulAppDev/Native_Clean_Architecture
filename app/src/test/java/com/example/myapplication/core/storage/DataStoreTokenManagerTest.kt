// [Phase 2 - Step 1] Added unit tests for DataStoreTokenManager using JUnit, MockK, Turbine, and Coroutines Test
package com.example.myapplication.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreTokenManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createDataStore(scope: TestScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("test_tokens_${System.nanoTime()}.preferences_pb") }
        )

    private fun createMockCipher(): TokenCipher = mockk {
        every { encrypt(any()) } answers { "enc:${firstArg<String>()}" }
        every { decrypt(any()) } answers {
            val raw = firstArg<String>()
            if (raw.startsWith("enc:")) raw.removePrefix("enc:") else null
        }
    }

    @Test
    fun `saveTokens encrypts and exposes decrypted access and refresh tokens`() = runTest {
        val dataStore = createDataStore(TestScope(UnconfinedTestDispatcher(testScheduler) + Job()))
        val cipher = createMockCipher()
        val tokenManager = DataStoreTokenManager(dataStore, cipher)

        tokenManager.saveTokens(
            accessToken = "access_123",
            refreshToken = "refresh_456"
        )

        verify { cipher.encrypt("access_123") }
        verify { cipher.encrypt("refresh_456") }

        assertEquals("access_123", tokenManager.getAccessToken())
        assertEquals("refresh_456", tokenManager.getRefreshToken())

        tokenManager.accessToken.test {
            assertEquals("access_123", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        tokenManager.refreshToken.test {
            assertEquals("refresh_456", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `saveAccessToken updates only access token and preserves refresh token`() = runTest {
        val dataStore = createDataStore(TestScope(UnconfinedTestDispatcher(testScheduler) + Job()))
        val cipher = createMockCipher()
        val tokenManager = DataStoreTokenManager(dataStore, cipher)

        tokenManager.saveTokens("old_access", "keep_refresh")
        tokenManager.saveAccessToken("new_access")

        assertEquals("new_access", tokenManager.getAccessToken())
        assertEquals("keep_refresh", tokenManager.getRefreshToken())
    }

    @Test
    fun `clearTokens removes both access and refresh tokens`() = runTest {
        val dataStore = createDataStore(TestScope(UnconfinedTestDispatcher(testScheduler) + Job()))
        val cipher = createMockCipher()
        val tokenManager = DataStoreTokenManager(dataStore, cipher)

        tokenManager.saveTokens("access_123", "refresh_456")
        tokenManager.clearTokens()

        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
    }

    @Test
    fun `decryption failure safely returns null`() = runTest {
        val dataStore = createDataStore(TestScope(UnconfinedTestDispatcher(testScheduler) + Job()))
        val cipher = mockk<TokenCipher> {
            every { encrypt(any()) } returns "corrupted_payload"
            every { decrypt("corrupted_payload") } returns null
        }
        val tokenManager = DataStoreTokenManager(dataStore, cipher)

        tokenManager.saveTokens("access_123", "refresh_456")

        assertNull(tokenManager.getAccessToken())
        assertNull(tokenManager.getRefreshToken())
    }
}
