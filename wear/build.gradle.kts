plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android {
    namespace = "com.pulsr.galaxy.wear"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pulsr.galaxy.wear"
        minSdk = 34 // Wear OS 5 (Galaxy Watch 7)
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
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Wearable Data Layer para sincronizar SDNN/RMSSD noturnos com o Galaxy S25
    implementation("com.google.android.gms:play-services-wearable:18.2.0")

    // Samsung Health Sensor SDK: adicionar o .aar oficial em wear/libs/ quando baixar do Samsung Developer
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar", "*.jar"))))
}
