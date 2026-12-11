plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}


kotlin {

    android {
        namespace = "com.markettwits.settings.impl"
    }

    sourceSets {
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.haze.glass)
        }
        commonMain.dependencies {
            implementation(projects.components.core.intent.api)
            implementation(projects.components.core.intent.impl)
            implementation(projects.components.selfupdater.components)
            implementation(projects.components.selfupdater.api)
            implementation(projects.components.selfupdater.ver)
            implementation(projects.components.settings.api)
            implementation(libs.kotlinx.serialization.json)
            implementation(projects.components.core.cache)
            implementation(projects.components.core.errors)
            implementation(projects.components.core.ui)
            implementation(projects.components.core.theme)
            implementation(libs.koin.core)
            implementation(projects.components.core.koin)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.bundles.decompose.compose)
            implementation(libs.bundles.mviKotlin)
        }
    }
}
