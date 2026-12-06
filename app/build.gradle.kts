plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // [Phase 1 - Step 1] Applied Kotlin Serialization plugin for @Serializable JSON models and type-safe routes
    alias(libs.plugins.kotlin.serialization)
    // [Phase 1 - Step 1] Applied KSP plugin for Hilt annotation processing on AGP 9
    alias(libs.plugins.ksp)
    // [Phase 1 - Step 1] Applied Hilt Android Gradle plugin for dependency injection
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.myapplication"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // [Phase 1 - Step 3] Enabled BuildConfig so NetworkModule can switch HTTP logging via BuildConfig.DEBUG
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    // [Phase 1 - Step 1] Replaced individual Compose dependencies with Compose bundle (includes Lifecycle & ViewModel Compose)
    implementation(libs.bundles.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // [Phase 1 - Step 1] Added Navigation Compose & Hilt Navigation Compose via navigation bundle
    implementation(libs.bundles.navigation)

    // [Phase 1 - Step 1] Added Hilt DI runtime and KSP compiler
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // [Phase 1 - Step 1] Added OkHttp BOM and Retrofit + OkHttp networking bundle
    implementation(platform(libs.okhttp.bom))
    implementation(libs.bundles.networking)

    // [Phase 1 - Step 1] Added Kotlinx Serialization JSON library
    implementation(libs.kotlinx.serialization.json)

    // [Phase 1 - Step 1] Added Coroutines & Flow (core + Android) via coroutines bundle
    implementation(libs.bundles.coroutines)

    // [Phase 1 - Step 1] Added Jetpack Preferences DataStore for async key-value storage
    implementation(libs.androidx.datastore.preferences)

    // [Phase 1 - Step 1] Replaced standalone JUnit with unit testing bundle (JUnit + MockK + Turbine + Coroutines Test)
    testImplementation(libs.bundles.testing.unit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    // [Phase 1 - Step 1] Grouped existing instrumented test dependencies into testing-android bundle
    androidTestImplementation(libs.bundles.testing.android)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    // [Phase 1 - Step 1] Added LeakCanary as debugImplementation so leak detection runs only in debug builds
    debugImplementation(libs.leakcanary.android)
}
