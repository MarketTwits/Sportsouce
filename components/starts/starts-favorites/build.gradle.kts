plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    android {
        namespace = "com.markettwits.starts.favorites"
    }

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        commonMain.dependencies {
            implementation(projects.components.core.time)
            implementation(projects.components.core.ui)
            implementation(projects.components.core.intent.api)
            implementation(projects.components.core.intent.composable)
            implementation(projects.components.core.koin)
            implementation(projects.components.core.errors)
            implementation(projects.components.deeplink.api)
            implementation(libs.koin.core)
            implementation(libs.bundles.decompose.compose)
            implementation(projects.components.starts.startsCommon)
            implementation(projects.components.core.log)
            implementation(projects.components.auth.authService)
            implementation(libs.bundles.mviKotlin)
        }
    }
}
