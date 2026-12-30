@file:OptIn(org.jetbrains.kotlin.gradle.ExternalKotlinTargetApi::class)

plugins {
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.multiplatform")
}

commonKmpJava()

val hasCommonTests = layout.projectDirectory.dir("src/commonTest").asFile.isDirectory
val hasAndroidHostTests = layout.projectDirectory.dir("src/androidHostTest").asFile.isDirectory

kotlin {
    android {
        commonAndroid()
        if (hasCommonTests || hasAndroidHostTests) {
            withHostTest {
                // Only Android-specific tests (Robolectric) need the merged manifest and resources.
                isIncludeAndroidResources = hasAndroidHostTests
            }
        }
    }
    if (providers.gradleProperty("sportsauce.ios").orNull == "true") {
        iosArm64()
        iosSimulatorArm64()
    }
    jvm()
    js {
        browser()
        nodejs()
    }
}
