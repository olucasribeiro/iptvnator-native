plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.lucas.iptvnator.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lucas.iptvnator.tv"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:player"))
    implementation(project(":core:database"))
    implementation(project(":core:database"))

    implementation(platform(libs.compose.bom))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation(libs.tv.material)
    implementation(libs.tv.foundation)
    implementation(libs.compose.material3)
    implementation(libs.coil.compose)
}
