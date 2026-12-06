// [Phase 1 - Step 3] Added Application class with @HiltAndroidApp to bootstrap Hilt's root DI container
package com.example.myapplication

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MyApplication : Application()
