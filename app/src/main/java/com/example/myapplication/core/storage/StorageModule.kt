// [Phase 1 - Step 3] Added Hilt StorageModule providing a singleton Jetpack Preferences DataStore
package com.example.myapplication.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    private const val PREFERENCES_NAME = "app_preferences"

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile(PREFERENCES_NAME) }
    )

    // [Phase 2 - Step 1] Provided singleton Android Keystore AES-GCM TokenCipher for encrypting tokens
    @Provides
    @Singleton
    fun provideTokenCipher(): TokenCipher = AndroidKeystoreTokenCipher()

    // [Phase 2 - Step 1] Provided singleton TokenManager backed by Jetpack DataStore + TokenCipher
    @Provides
    @Singleton
    fun provideTokenManager(
        dataStore: DataStore<Preferences>,
        tokenCipher: TokenCipher
    ): TokenManager = DataStoreTokenManager(
        dataStore = dataStore,
        tokenCipher = tokenCipher
    )
}
