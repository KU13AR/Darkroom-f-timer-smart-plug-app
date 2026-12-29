buildscript {
    dependencies {
        // Pins the Kotlin version used by the Android plugin's built-in Kotlin support.
        classpath(libs.kotlin.gradle)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
