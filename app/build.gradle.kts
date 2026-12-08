import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun readSigningProp(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: project.findProperty(name)?.toString()?.takeIf { it.isNotBlank() }

val signKeystorePath = readSigningProp("SIGN_KEYSTORE_PATH")
val signKeystorePassword = readSigningProp("KEYSTORE_PASSWORD")
val signKeyAlias = readSigningProp("KEY_ALIAS")
val signKeyPassword = readSigningProp("KEY_PASSWORD")

val hasReleaseSigning = !signKeystorePath.isNullOrBlank() &&
    !signKeystorePassword.isNullOrBlank() &&
    !signKeyAlias.isNullOrBlank() &&
    !signKeyPassword.isNullOrBlank() &&
    file(signKeystorePath).exists()

android {
    namespace = "com.j1uye.hyperbili"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.j1uye.hyperbili"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(signKeystorePath!!)
                storePassword = signKeystorePassword
                keyAlias = signKeyAlias
                keyPassword = signKeyPassword
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(fileTree("libs") { include("*.aar") })

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Miuix HyperOS design system
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons)
    implementation(libs.miuix.squircle)

    // Haze 2.x progressive blur & glassmorphism
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.glass)

    // AndroidX Media3 (ExoPlayer + UI + OkHttp DataSource)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.datasource.okhttp)
    implementation(libs.media3.common)

    // Coil 3 image loading
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Networking, Serialization, Coroutines, DataStore, QR Code
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.zxing.core)
}
