@file:Suppress("UnstableApiUsage")
@file:OptIn(org.jetbrains.kotlin.gradle.ExternalKotlinTargetApi::class)

import com.markettwits.sportsouce.extensions.libs

plugins {
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("kotlin.multiplatform.convention")
}

// Compose 1.13 copies rather than syncs Android assets. On input changes, rebuild just
// this task's generated Compose tree so deleted files cannot leak into subsequent APKs.
tasks.matching { it.name == "copyAndroidMainComposeResourcesToAndroidAssets" }.configureEach {
    doFirst {
        val generated = outputs.files.singleFile.resolve("composeResources")
        check(generated.deleteRecursively()) { "Could not clear generated Compose assets at $generated" }
    }
}

kotlin {
    android {
        androidResources {
            enable = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.tooling.preview)
        }
    }
}
