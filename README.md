# Native_Clean_Architecture

Short, chronological log of each phase and step—showing **which files were touched**, **why each file matters**, **what was added**, and **why**.

---

## Phase 1: Project Foundation & Dependencies

### Step 1: Gradle Version Catalog & Core Libraries

> All newly added lines in the files below are marked with a `[Phase 1 - Step 1]` comment right above them so you can open any file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`gradle/libs.versions.toml`** — *Central Dependency Catalog*
   - **Why it matters:** Single source of truth for all library versions, Maven coordinates, dependency bundles, and Gradle plugins so versions never conflict across modules.
   - **What was done:**
     - `[versions]` — Unified `lifecycle` (`2.11.1`) and added versions for `ksp`, `navigationCompose`, `hilt`, `hiltNavigationCompose`, `retrofit`, `okhttpBom`, `kotlinxSerialization`, `coroutines`, `datastore`, `leakcanary`, `mockk`, and `turbine`.
     - `[libraries]` — Added all library coordinates and linked Compose/OkHttp artifacts to their BOMs.
     - `[bundles]` — Grouped related libraries (`compose`, `navigation`, `networking`, `coroutines`, `testing-unit`, `testing-android`) to keep module build files clean.
     - `[plugins]` — Added `kotlin-serialization`, `ksp`, and `hilt` plugins.

2. **`build.gradle.kts` (Root)** — *Project-Wide Plugin Registry*
   - **Why it matters:** Declares plugin versions once at the top level (`apply false`) so every sub-module uses the exact same plugin versions without repeating them.
   - **What was done:** Registered `kotlin-serialization`, `ksp`, and `hilt` plugins from the Version Catalog.

3. **`app/build.gradle.kts`** — *App Module Build Configuration*
   - **Why it matters:** Controls which plugins and libraries are actually compiled into the `:app` module and under which scope (`implementation`, `ksp`, `debugImplementation`, `testImplementation`).
   - **What was done:**
     - Applied `kotlin-serialization`, `ksp`, and `hilt` plugins.
     - Wired Compose, Navigation, Networking (Retrofit + OkHttp BOM), Kotlinx Serialization, Coroutines, DataStore, Hilt (`ksp`), debug-only LeakCanary, and Unit/UI test bundles.

---

#### Library Summary (What Each Library Does)

| Library | Version | Purpose (Short) |
| --- | --- | --- |
| **Jetpack Compose** | BOM `2026.02.01` + Lifecycle `2.11.1` | Declarative Kotlin UI toolkit (no XML). Includes Material 3, previews, `collectAsStateWithLifecycle()`, and Compose ViewModel support. |
| **Hilt (+ KSP)** | Hilt `2.60.1`, KSP `2.3.6` | Compile-time Dependency Injection (`@HiltViewModel`, `@Inject`). Uses **KSP** for fast codegen since legacy `kapt` is incompatible with AGP 9. |
| **Retrofit** | `3.0.0` | Type-safe REST API client (`@GET`, `@POST`, `suspend` calls) paired with `converter-kotlinx-serialization` for JSON mapping. |
| **OkHttp** | BOM `5.5.1` | Core HTTP engine under Retrofit (connection pooling, timeouts, auth interceptors) + `logging-interceptor` for debugging API traffic. |
| **Kotlinx Serialization** | `1.9.0` (plugin `2.2.10`) | Official reflection-free Kotlin JSON parser (`@Serializable`); fast, null-safe, and used for type-safe Navigation routes. |
| **Coroutines & Flow** | `1.10.2` | Runs async work off the UI thread (`suspend` functions) and streams reactive UI state (`Flow`, `StateFlow`, `SharedFlow`) + `coroutines-test` for testing. |
| **Jetpack DataStore** | `1.3.0` | Async, Coroutines/Flow-based replacement for `SharedPreferences` to save key-value settings without blocking the main thread. |
| **Navigation Compose** | `2.10.2` (+ Hilt Nav `1.4.0`) | Handles Compose screen navigation, back stack, type-safe routes, and destination-scoped `hiltViewModel()`. |
| **LeakCanary** | `2.14` (`debugImplementation`) | Auto-detects memory leaks during development. Debug-only so it never ships in release builds. |
| **JUnit + MockK + Turbine** | `4.13.2` / `1.14.12` / `1.2.1` | Unit testing stack: **JUnit** runs tests, **MockK** mocks Kotlin classes & `suspend` functions, **Turbine** tests `Flow` emissions cleanly. |

---

#### Key Notes & Verification
- **Why KSP `2.3.6` + Hilt `2.60.1`:** Project runs **AGP `9.5.3`**, **Gradle `9.6.0`**, and **Kotlin `2.2.10`** (AGP 9 has built-in Kotlin and does not support `kapt`).
- **Verified:** Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** (KSP, Hilt, Kotlin compile, APK assembly, unit tests, and Gradle Configuration Cache all passed).

---

### Step 2: Clean Architecture Folder Structure

> All moved/updated lines and new package `.gitkeep` markers are tagged with `[Phase 1 - Step 2]` so you can inspect any file/folder and match it directly with this log.

#### Folder Tree (`app/src/main/java/com/example/myapplication/`)

```text
├── MainActivity.kt
├── core/
│   ├── common/          # Shared utilities, Result wrappers, dispatchers
│   ├── network/         # Retrofit, OkHttp, interceptors, API config
│   ├── storage/         # Jetpack DataStore & local storage helpers
│   └── ui/theme/        # Color.kt, Theme.kt, Type.kt (moved from ui/theme/)
└── feature/
    ├── auth/
    │   ├── data/        # Auth DTOs, API/local sources, repository impl
    │   ├── domain/      # Auth models, repository interface, use cases
    │   └── presentation/# Auth Compose screens, ViewModels, UI state
    └── home/
        ├── data/        # Home DTOs, API/local sources, repository impl
        ├── domain/      # Home models, repository interface, use cases
        └── presentation/# Home Compose screens, ViewModels, UI state
```

#### Files & Folders Handled (Why It Matters & What Was Done)

1. **`core/network/`, `core/storage/`, `core/common/`** — *Shared Core Infrastructure*
   - **Why it matters:** Keeps reusable, app-wide code (networking, DataStore, utilities) in one place so features don't duplicate setup logic.
   - **What was done:** Created each package with a `.gitkeep` file (commented with `[Phase 1 - Step 2]`) so Git tracks the empty packages cleanly.

2. **`core/ui/theme/` (`Color.kt`, `Theme.kt`, `Type.kt`)** — *Centralized App Design System*
   - **Why it matters:** Theme tokens (colors, typography, Material 3 theme) are shared across every feature, so they belong in `core/ui/theme/` rather than a root `ui/` folder.
   - **What was done:** Moved `Color.kt`, `Theme.kt`, and `Type.kt` from `ui/theme/` into `core/ui/theme/`, updated their `package` to `com.example.myapplication.core.ui.theme`, and removed the old `ui/` directory.

3. **`MainActivity.kt`** — *App Entry Point*
   - **Why it matters:** Hosts the root Compose content and wraps the app in `MyApplicationTheme`.
   - **What was done:** Updated the `MyApplicationTheme` import to `com.example.myapplication.core.ui.theme.MyApplicationTheme`.

4. **`feature/auth/` & `feature/home/` (`data/`, `domain/`, `presentation/`)** — *Feature-First Clean Architecture*
   - **Why it matters:** Isolates each feature into 3 clear layers so business rules stay independent of UI and network/database frameworks:
     - **`data/`** — Talks to APIs/DataStore (DTOs, data sources, repository implementations).
     - **`domain/`** — Pure Kotlin business logic (domain models, repository interfaces, use cases).
     - **`presentation/`** — UI layer (Jetpack Compose screens, ViewModels, UI state/events).
   - **What was done:** Created `data/`, `domain/`, and `presentation/` packages under both `feature/auth/` and `feature/home/` with `[Phase 1 - Step 2]` `.gitkeep` markers.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 3s (all theme moves, updated imports, KSP/Hilt tasks, and unit tests passed).

---

### Step 3: Dependency Injection (Hilt)

> All newly added files and modified lines are marked with `[Phase 1 - Step 3]` so you can open each file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`MyApplication.kt`** — *Hilt Root Application Entry Point*
   - **Why it matters:** Hilt requires an `Application` class annotated with `@HiltAndroidApp` to trigger code generation and create the app-wide `SingletonComponent` dependency graph.
   - **What was done:** Created `MyApplication : Application()` with `@HiltAndroidApp`.

2. **`app/src/main/AndroidManifest.xml`** — *App Manifest*
   - **Why it matters:** Android won't launch `MyApplication` unless it is declared via `android:name`, and network calls require the `INTERNET` permission.
   - **What was done:** Added `<uses-permission android:name="android.permission.INTERNET" />` and set `android:name=".MyApplication"` on `<application>`.

3. **`MainActivity.kt`** — *UI Activity Entry Point*
   - **Why it matters:** `@AndroidEntryPoint` enables Hilt injection inside `MainActivity` and allows Compose screens/Navigation to retrieve `@HiltViewModel` instances.
   - **What was done:** Added `@AndroidEntryPoint` to `MainActivity`.

4. **`app/build.gradle.kts`** — *Build Features Config*
   - **Why it matters:** Needed to read `BuildConfig.DEBUG` safely so HTTP body logging only runs in debug builds.
   - **What was done:** Enabled `buildConfig = true` inside `buildFeatures { ... }`.

5. **`core/network/NetworkModule.kt`** — *Hilt Networking Module*
   - **Why it matters:** Provides app-wide singletons for networking so every API service shares one configured `OkHttpClient`, `Json` serializer, and `Retrofit` instance (removed redundant `core/network/.gitkeep`).
   - **What was done:** Installed in `SingletonComponent` with `@Provides @Singleton` functions for `Json`, `HttpLoggingInterceptor` (`BODY` in debug, `NONE` in release), `OkHttpClient` (30s timeouts), and `Retrofit` (with Kotlinx Serialization converter).

6. **`core/storage/StorageModule.kt`** — *Hilt Local Storage Module*
   - **Why it matters:** Guarantees only **one** `DataStore<Preferences>` instance exists per file in the entire app (multiple instances throw an `IllegalStateException` at runtime) (removed redundant `core/storage/.gitkeep`).
   - **What was done:** Installed in `SingletonComponent` providing a singleton `DataStore<Preferences>` (`app_preferences`) via `PreferenceDataStoreFactory`.

7. **`core/di/RepositoryModule.kt`** — *Hilt Repository Binding Module*
   - **Why it matters:** Connects Clean Architecture `domain` repository interfaces to `data` implementations using `@Binds` (lighter than `@Provides` because Hilt generates less boilerplate).
   - **What was done:** Created `abstract class RepositoryModule` installed in `SingletonComponent`, ready for `@Binds @Singleton` entries as `auth` and `home` repositories are built.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 10s (`generateDebugBuildConfig`, `kspDebugKotlin`, `hiltAggregateDepsDebug`, `hiltJavaCompileDebug`, `assembleDebug`, and `testDebugUnitTest` all passed with Configuration Cache stored).

---

## Phase 2: Authentication & Security Infrastructure

### Step 1: Secure Token Storage (`TokenManager` + DataStore + Android Keystore)

> All newly added files and modified lines are marked with `[Phase 2 - Step 1]` so you can open each file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`core/storage/TokenCipher.kt`** — *Android Keystore AES-GCM Encryption Helper*
   - **Why it matters:** Plain Jetpack DataStore writes unencrypted files to disk, while `EncryptedSharedPreferences` (`security-crypto`) is deprecated. Using Android's built-in **AndroidKeyStore** (`AES/GCM/NoPadding`, 256-bit key + 12-byte IV) encrypts tokens natively with zero extra dependencies, and the `TokenCipher` interface keeps `TokenManager` easily testable.
   - **What was done:** Added `TokenCipher` interface and `AndroidKeystoreTokenCipher` (`encrypt`, safe `decrypt` returning `null` on corrupted payloads).

2. **`core/storage/TokenManager.kt`** — *Secure Auth Token Manager*
   - **Why it matters:** Central, Coroutines/Flow-based API to securely store, read, update, and wipe `accessToken` and `refreshToken` off the main thread (ready for OkHttp auth interceptors, token refresh authenticators, and logout flows).
   - **What was done:** Added `TokenManager` interface and `DataStoreTokenManager` (`accessToken` / `refreshToken` Flows, `getAccessToken()`, `getRefreshToken()`, `saveTokens()`, `saveAccessToken()`, `clearTokens()`, and safe `IOException` handling).

3. **`core/storage/StorageModule.kt`** — *Hilt Storage DI Providers*
   - **Why it matters:** Makes `TokenCipher` and `TokenManager` injectable as `@Singleton` across networking, auth, and ViewModel layers.
   - **What was done:** Added `@Provides @Singleton` providers for `TokenCipher` and `TokenManager`.

4. **`app/src/test/.../core/storage/DataStoreTokenManagerTest.kt`** — *Unit Tests*
   - **Why it matters:** Verifies encryption, decryption, token updates, clearing, and corruption safety without needing an emulator.
   - **What was done:** Added 4 unit tests using **JUnit + MockK + Turbine + Coroutines Test**.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 7s (all 4 `DataStoreTokenManagerTest` cases, Hilt codegen, and APK build passed).

---

### Step 2: OkHttp `AuthInterceptor`

> All newly added files and modified lines are marked with `[Phase 2 - Step 2]` so you can open each file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`core/network/AuthInterceptor.kt`** — *Automatic Bearer Token Header Interceptor*
   - **Why it matters:** Centralizes auth header injection so individual Retrofit API endpoints never have to manually pass `@Header("Authorization")`.
   - **What was done:** Created `@Singleton` Hilt-injectable `AuthInterceptor` that reads `accessToken` from `TokenManager` and adds `Authorization: Bearer <token>` to outgoing requests. Safely skips blank/null tokens, preserves explicit `Authorization` headers, and supports `@Headers(AuthInterceptor.NO_AUTH_HEADER)` (stripping the internal marker header before sending) for public endpoints like login/register.

2. **`core/network/NetworkModule.kt`** — *OkHttpClient Interceptor Wiring*
   - **Why it matters:** Connects `AuthInterceptor` into the shared `OkHttpClient` used by Retrofit so every API call automatically runs through it.
   - **What was done:** Injected `AuthInterceptor` into `provideOkHttpClient(...)` and registered it **before** `HttpLoggingInterceptor` so debug logs show the final outgoing headers.

3. **`app/src/test/.../core/network/AuthInterceptorTest.kt`** — *Unit Tests*
   - **Why it matters:** Ensures auth headers are attached reliably and public/custom requests are never broken.
   - **What was done:** Added 4 unit tests using **JUnit + MockK** covering valid Bearer attachment, null/blank tokens, pre-existing `Authorization` headers, and `No-Authentication` public endpoints.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 5s (all `AuthInterceptorTest` and `DataStoreTokenManagerTest` cases, Hilt codegen, and APK build passed).

---

### Step 3: OkHttp `TokenAuthenticator` (401 Handling & Auto-Logout)

> All newly added files and modified lines are marked with `[Phase 2 - Step 3]` so you can open each file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`core/common/SessionManager.kt`** — *Reactive Session / Logout Broadcaster*
   - **Why it matters:** Clearing tokens on disk isn't enough—the UI/Navigation layer needs an instant signal to redirect the user back to Login when token refresh fails (removed redundant `core/common/.gitkeep`).
   - **What was done:** Added `@Singleton` `SessionManager` exposing `sessionEvents: SharedFlow<SessionEvent>` with `notifySessionExpired()`.

2. **`core/network/TokenRefreshApi.kt`** — *Dedicated `/auth/refresh` Endpoint*
   - **Why it matters:** Defines the typed `@POST("auth/refresh")` contract and `@Serializable` request/response DTOs (`RefreshTokenRequest`, `RefreshTokenResponse`).
   - **What was done:** Added `TokenRefreshApi` and its Kotlinx Serialization DTOs.

3. **`core/network/TokenAuthenticator.kt`** — *Automatic 401 Recovery & Logout*
   - **Why it matters:** Intercepts `401 Unauthorized` responses transparently so screens don't fail when an access token expires, while safely handling concurrent 401s and forcing logout if refresh fails.
   - **What was done:** Implemented OkHttp `Authenticator` with:
     - `MAX_RETRY_COUNT = 2` guard against infinite 401 loops.
     - `synchronized(this)` double-check so parallel 401 calls reuse an already-refreshed token instead of calling `/auth/refresh` multiple times.
     - Background `/auth/refresh` call → saves new tokens in `TokenManager` → retries failed request with `Authorization: Bearer <newToken>`.
     - On missing refresh token or refresh failure → calls `tokenManager.clearTokens()` + `sessionManager.notifySessionExpired()` and returns `null`.

4. **`core/network/NetworkModule.kt`** — *Isolated Refresh Client & Authenticator Wiring*
   - **Why it matters:** Running `TokenRefreshApi` on a separate clean `OkHttpClient` (without `AuthInterceptor` or `TokenAuthenticator`) prevents both Hilt circular dependencies and recursive 401 loops.
   - **What was done:** Added `provideTokenRefreshApi(...)` with its own clean `OkHttpClient` and registered `.authenticator(tokenAuthenticator)` on the main `OkHttpClient`.

5. **`app/src/test/.../core/network/TokenAuthenticatorTest.kt`** — *Unit Tests*
   - **Why it matters:** Verifies every 401 edge case reliably on the JVM.
   - **What was done:** Added 5 unit tests using **JUnit + MockK + Turbine + Coroutines Test** covering 401 refresh + retry, logout + `SessionExpired` emission on refresh failure, missing refresh token, concurrent refresh deduplication, and max retry limit.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 6s (all `TokenAuthenticatorTest`, `AuthInterceptorTest`, `DataStoreTokenManagerTest` cases, Hilt codegen, and APK build passed).

---

### Step 4: Centralized Error Handling (`Resource<out T>` & `safeApiCall`)

> All newly added files are marked with `[Phase 2 - Step 4]` so you can open each file and match it directly with this log.

#### Files Handled (Why It Matters & What Was Done)

1. **`core/common/Resource.kt`** — *Unified Result & Typed Error Wrapper*
   - **Why it matters:** Gives repositories, use cases, and ViewModels one consistent contract (`Loading`, `Success`, `Error`) with strongly typed error categories instead of scattered `try/catch` blocks or fragile error strings.
   - **What was done:** Added `sealed interface Resource<out T>` (`Loading`, `Success`, `Error`), `sealed interface AppError` (`Network`, `Timeout`, `Client(code)`, `Server(code)`, `Serialization`, `Unknown`), and helper extensions (`map`, `onSuccess`, `onError`, `onLoading`).

2. **`core/network/SafeApiCall.kt`** — *Central Network Exception & HTTP Error Mapper*
   - **Why it matters:** Wraps any Retrofit `Response<T>` call so every network failure (`UnknownHostException`, `ConnectException`, `IOException`, `SocketTimeoutException`, `SerializationException`, HTTP `4xx`/`5xx`) is converted into a clean `Resource.Error` in one place—while always rethrowing `CancellationException` to preserve coroutine structured concurrency.
   - **What was done:** Added `safeApiCall { ... }`, `safeApiFlow { ... }` (emits `Loading` → result), and JSON error-body parsing (`message` / `error` fields) with sensible fallback messages for 400–599 codes.

3. **`app/src/test/.../core/network/SafeApiCallTest.kt`** — *Unit Tests*
   - **Why it matters:** Verifies every exception and HTTP error mapping path reliably on the JVM.
   - **What was done:** Added 9 unit tests using **JUnit + Turbine + Coroutines Test** covering 200 Success, No Internet, Timeout, HTTP 400 JSON parsing, HTTP 500, Serialization error, `CancellationException` rethrow, `safeApiFlow` emissions, and `Resource.map`.

#### Verification
- Ran `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** in 5s (all unit tests across Phase 2 and APK build passed).
