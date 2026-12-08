plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android {
    namespace = "com.pulsr.galaxy.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pulsr.galaxy.app"
        minSdk = 33 // Android 13+ garante AGSL RuntimeShader e Health Connect nativo
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }
}

dependencies {
    implementation(project(":core:engine"))

    implementation(platform("androidx.compose:compose-bom:2024.11.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Health Connect (leitura passiva dos dados sincronizados pelo Samsung Health no S25)
    implementation("androidx.health.connect:connect-client:1.1.0-alpha11")

    // Wearable Data Layer (recebe pacotes IBI/HRV do Galaxy Watch 7)
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
