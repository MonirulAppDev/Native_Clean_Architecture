// [Phase 1 - Step 3] Added Hilt RepositoryModule for binding domain repository interfaces to data implementations
package com.example.myapplication.core.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    // Bind feature repositories here using @Binds @Singleton as auth & home data layers are implemented.
    // Example:
    // @Binds
    // @Singleton
    // abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
}
