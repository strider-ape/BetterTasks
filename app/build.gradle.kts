import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.striderape.bettertasks"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.striderape.bettertasks"
        minSdk = 31 // RemoteViews collection items and Material You colors
        targetSdk = 36
        versionCode = 2
        versionName = "0.1.1"
    }

    // Release key: release.jks + keystore.properties in the project root (both git-ignored;
    // backup in Drive: Projects/Better Tasks Signing Keys/). Without them, builds use the debug key.
    val signingProps = Properties().apply {
        val file = rootProject.file("keystore.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
    val releaseSigning = if (signingProps.isNotEmpty()) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(signingProps.getProperty("storeFile"))
            storePassword = signingProps.getProperty("storePassword")
            keyAlias = signingProps.getProperty("keyAlias")
            keyPassword = signingProps.getProperty("keyPassword")
        }
    } else {
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            // R8 strips the unused parts of Compose and the libraries: ~23 MB → a few MB.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = releaseSigning
        }
        // Same key as release, so a debug build installs over the released app.
        debug {
            signingConfig = releaseSigning
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
}
