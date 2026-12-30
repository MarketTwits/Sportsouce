@file:Suppress("UnstableApiUsage")

plugins {
    alias(libs.plugins.kotlin.kmp.convention)
}
kotlin {

    android {
        namespace = "com.markettwits.intent.impl"
        androidResources {
            enable = true
        }
    }

    applyDefaultHierarchyTemplate()
    sourceSets {
        findByName("iosMain")?.dependencies { implementation(libs.ktor.client.darwin) }
        androidMain.dependencies {
            implementation(libs.androidx.core)
        }
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.core)
            implementation(libs.koin.core)
            implementation(projects.components.core.intent.api)
        }
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }
}
