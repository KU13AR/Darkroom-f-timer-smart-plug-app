plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "cz.kubav.darkroomtimer"
    compileSdk = 37

    defaultConfig {
        applicationId = "cz.kubav.darkroomtimer"
        minSdk = 26
        // Do not raise to 37: it brings the local network permission and its bright system prompt.
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 4
        versionName = "0.3.1-beta"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.datastore)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.okhttp)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)
}

// Test classes are independent (own server ports, virtual time), so they run side by side.
tasks.withType<Test>().configureEach {
    maxParallelForks = 3
}
