// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // [Phase 1 - Step 1] Registered Kotlin Serialization plugin for sub-modules via Version Catalog
    alias(libs.plugins.kotlin.serialization) apply false
    // [Phase 1 - Step 1] Registered KSP plugin for annotation processing (Hilt compiler)
    alias(libs.plugins.ksp) apply false
    // [Phase 1 - Step 1] Registered Hilt Android plugin for dependency injection
    alias(libs.plugins.hilt) apply false
}
