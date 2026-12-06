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
