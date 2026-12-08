buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Align AGP 9 built-in Kotlin toolchain to 2.4.21
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
