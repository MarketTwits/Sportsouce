plugins {
    alias(libs.plugins.kotlin.kmp.convention)
    alias(libs.plugins.kotlin.kmp.compose.convention)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {

    android {
        namespace = "com.markettwits.registrations"
    }

    sourceSets.commonTest.dependencies {
        implementation(libs.kotlin.test)
        implementation(libs.kotlinx.coroutines.test)
    }

    sourceSets.androidMain.dependencies { implementation(libs.compose.activity) }

    sourceSets.commonMain.dependencies {
            implementation(projects.components.core.buildConfig)
        
        implementation(projects.components.auth.authService)
        implementation(projects.components.auth.authCloud)
        implementation(libs.ktor.core)
        implementation(libs.kotlinx.datetime)
        implementation(projects.components.profile.cloud)
        implementation(projects.components.core.ui)
        implementation(projects.components.start.start)
        implementation(projects.components.core.koin)
        implementation(projects.components.deeplink.api)
        implementation(projects.components.core.time)
        implementation(projects.components.core.log)
        implementation(projects.components.core.intent.api)
        implementation(projects.components.core.intent.composable)
        implementation(projects.components.core.intent.impl)
        implementation(projects.components.core.capturable)
        implementation(projects.components.core.cache)
        implementation(projects.components.core.errors)
        implementation(projects.components.core.cloud)
        implementation(projects.components.analytics.crashlytics)
        implementation(projects.components.bottombar)
        implementation(libs.koin.core)
        implementation(libs.kotlinx.serialization.json)
        implementation(libs.bundles.decompose.compose)
        implementation(libs.bundles.mviKotlin)
    }
}
