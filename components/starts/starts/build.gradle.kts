plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {

    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }

    sourceSets.jvmTest.dependencies {
        implementation(libs.haze.glass)
    }

    android {
        namespace = "com.markettwits.starts"
    }

    sourceSets.commonMain.dependencies {
        implementation(projects.components.settings.impl)
        implementation(projects.components.selfupdater.components)
        implementation(projects.components.core.time)
        implementation(projects.components.core.cache)
        implementation(projects.components.core.errors)
        implementation(projects.components.core.koin)
        implementation(projects.components.start.start)
        implementation(projects.components.start.startSearch)
        implementation(projects.components.core.ui)
            implementation(projects.components.notification.api)
            implementation(projects.components.notification.impl)
        implementation(projects.components.analytics.crashlytics)
        implementation(projects.components.starts.startsCommon)
        implementation(projects.components.deeplink.api)
        implementation(libs.koin.core)
        implementation(libs.bundles.decompose.compose)
        implementation(libs.kotlinx.serialization.json)
    }
}
